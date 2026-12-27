package com.medihale.entegrasyon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medihale.Sunucu;
import com.medihale.Veritabani;
import com.medihale.ajan.SiteIstemcisi;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SunucuIT {

    private Sunucu sunucu;
    private String adres;

    @BeforeEach
    void baslat() throws Exception {
        sunucu = new Sunucu(new Veritabani("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1"), 0, false);
        sunucu.baslat();
        adres = "http://localhost:" + sunucu.port();
    }

    @AfterEach
    void durdur() {
        sunucu.close();
    }

    private SiteIstemcisi uye(String rol, String eposta) throws Exception {
        SiteIstemcisi istemci = new SiteIstemcisi(adres);
        HttpResponse<String> yanit = istemci.gonder("/kayit", Map.of("rol", rol, "ad", "Test " + rol,
                "eposta", eposta, "sifre", "sifre-12345", "sehir", "Ankara", "tanitim", ""));
        assertEquals(303, yanit.statusCode());
        return istemci;
    }

    private static Map<String, String> ihaleFormu() {
        Map<String, String> f = new HashMap<>();
        f.put("baslik", "Serum Seti Alımı");
        f.put("kategori", "Sarf Malzemesi");
        f.put("istenenUrun", "Serum seti");
        f.put("miktar", "500");
        f.put("aciklama", "Servisler için serum seti alınacaktır.");
        f.put("yayinTarihi", LocalDate.now().toString());
        f.put("sonTarih", LocalDate.now().plusDays(3).toString());
        return f;
    }

    @Test
    void saglikAdresiCalistiginiBildirir() throws Exception {
        HttpResponse<String> yanit = new SiteIstemcisi(adres).getir("/saglik");

        assertEquals(200, yanit.statusCode());
        assertTrue(yanit.body().contains("calisiyor"));
    }

    @Test
    void kurumunEkledigiIhaleApidenOkunur() throws Exception {
        SiteIstemcisi kurum = uye("KURUM", "kurum@test.test");
        assertEquals(303, kurum.gonder("/ihale-ekle", ihaleFormu()).statusCode());

        JsonNode liste = new ObjectMapper().readTree(new SiteIstemcisi(adres).getir("/api/ihaleler?q=serum").body());

        assertEquals(1, liste.size());
        assertEquals("Serum Seti Alımı", liste.get(0).get("baslik").asText());
        assertEquals("Serum seti", liste.get(0).get("istenenUrun").asText());
        assertEquals(500, liste.get(0).get("miktar").asInt());
        assertEquals("ACIK", liste.get(0).get("durum").asText());
    }

    @Test
    void girisYapmayanIhaleEkleyemez() throws Exception {
        SiteIstemcisi ziyaretci = new SiteIstemcisi(adres);
        HttpResponse<String> yanit = ziyaretci.gonder("/ihale-ekle", ihaleFormu());

        assertEquals("/giris", yanit.headers().firstValue("Location").orElse(""));
        assertEquals("[]", ziyaretci.getir("/api/ihaleler").body());
    }

    @Test
    void firmaHesabiIhaleEkleyemez() throws Exception {
        assertEquals(403, uye("FIRMA", "firma@test.test").gonder("/ihale-ekle", ihaleFormu()).statusCode());
    }

    @Test
    void hataliTarihFormdaAciklanir() throws Exception {
        Map<String, String> form = ihaleFormu();
        form.put("sonTarih", LocalDate.now().minusDays(1).toString());

        HttpResponse<String> yanit = uye("KURUM", "kurum@test.test").gonder("/ihale-ekle", form);

        assertEquals(400, yanit.statusCode());
        assertTrue(yanit.body().contains("Son tarih, yayın tarihinden önce olamaz."));
    }

    @Test
    void basliktakiHtmlCalistirilmaz() throws Exception {
        Map<String, String> form = ihaleFormu();
        form.put("baslik", "<script>alert(1)</script>");
        uye("KURUM", "kurum@test.test").gonder("/ihale-ekle", form);

        String sayfa = new SiteIstemcisi(adres).getir("/ihaleler").body();

        assertFalse(sayfa.contains("<script>alert"));
        assertTrue(sayfa.contains("&lt;script&gt;alert"));
    }

    @Test
    void olmayanSayfa404Dondurur() throws Exception {
        assertEquals(404, new SiteIstemcisi(adres).getir("/ihale/99999").statusCode());
        assertEquals(404, new SiteIstemcisi(adres).getir("/yok").statusCode());
    }
}
