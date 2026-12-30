package com.medihale.entegrasyon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medihale.Sunucu;
import com.medihale.UrunTuru;
import com.medihale.Veritabani;
import com.medihale.ajan.SiteIstemcisi;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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
    void herUrunTurununFotografiVardir() throws Exception {
        SiteIstemcisi kurum = uye("KURUM", "kurum@test.test");
        for (UrunTuru tur : UrunTuru.LISTE) {
            Map<String, String> f = ihaleFormu();
            f.put("kategori", tur.kategori());
            f.put("istenenUrun", tur.ad());
            String ihale = kurum.gonder("/ihale-ekle", f).headers().firstValue("Location").orElseThrow();
            Matcher foto = Pattern.compile("src=\"(/gorsel/[^\"]+)\"").matcher(kurum.getir(ihale).body());

            assertTrue(foto.find(), tur.ad());
            HttpResponse<String> yanit = kurum.getir(foto.group(1));
            assertEquals(200, yanit.statusCode(), tur.ad() + ": " + foto.group(1));
            assertEquals("image/jpeg", yanit.headers().firstValue("Content-Type").orElse(""));
        }
    }

    @Test
    void urunFotografiAdinaYoksaKategorisineGoreSecilir() throws Exception {
        SiteIstemcisi firma = uye("FIRMA", "firma@test.test");
        firma.gonder("/urun-ekle", Map.of("ad", "Akülü TEKERLEKLİ SANDALYE", "kategori", "Hastane Mobilyası", "aciklama", "Katlanır"));
        String sayfam = firma.gonder("/urun-ekle", Map.of("ad", "Etajer", "kategori", "Hastane Mobilyası",
                "aciklama", "Çekmeceli")).headers().firstValue("Location").orElseThrow();
        String sayfa = firma.getir(sayfam).body();

        assertTrue(sayfa.contains("/gorsel/tekerlekli-sandalye.jpg"));
        assertTrue(sayfa.contains("/gorsel/hasta-yatagi.jpg"));
    }

    @Test
    void stildekiArkaPlanFotograflariAcilir() throws Exception {
        SiteIstemcisi ziyaretci = new SiteIstemcisi(adres);
        Matcher foto = Pattern.compile("url\\(([^)]+)\\)").matcher(ziyaretci.getir("/stil.css").body());

        assertTrue(foto.find());
        do {
            assertEquals(200, ziyaretci.getir(foto.group(1)).statusCode(), foto.group(1));
        } while (foto.find());
    }

    @Test
    void olmayanFotografBulunamadiDoner() throws Exception {
        SiteIstemcisi ziyaretci = new SiteIstemcisi(adres);

        assertEquals(404, ziyaretci.getir("/gorsel/olmayan.jpg").statusCode());
        assertEquals(404, ziyaretci.getir("/gorsel/../stil.css").statusCode());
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
    void kurumHesabiUrunEkleyemez() throws Exception {
        Map<String, String> urun = Map.of("ad", "Eldiven", "kategori", "Cerrahi Malzeme", "aciklama", "Kutu");

        assertEquals(403, uye("KURUM", "kurum@test.test").gonder("/urun-ekle", urun).statusCode());
    }

    @Test
    void cikisYapanKullaniciIhaleEkleyemez() throws Exception {
        SiteIstemcisi kurum = uye("KURUM", "kurum@test.test");
        assertEquals(200, kurum.getir("/ihale-ekle").statusCode());

        assertEquals(303, kurum.gonder("/cikis", Map.of()).statusCode());

        HttpResponse<String> yanit = kurum.gonder("/ihale-ekle", ihaleFormu());
        assertEquals("/giris", yanit.headers().firstValue("Location").orElse(""));
        assertEquals("[]", kurum.getir("/api/ihaleler").body());
    }

    @Test
    void cikistanSonraEskiOturumAnahtariGecersizdir() throws Exception {
        HttpClient cerezsiz = HttpClient.newHttpClient();
        HttpResponse<String> kayit = cerezsiz.send(HttpRequest.newBuilder(URI.create(adres + "/kayit"))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(
                        "rol=KURUM&ad=Hastane&eposta=k@test.test&sifre=sifre-12345&sehir=Ankara&tanitim=")).build(),
                HttpResponse.BodyHandlers.ofString());
        String cerez = kayit.headers().firstValue("Set-Cookie").orElseThrow().split(";")[0];
        HttpRequest form = HttpRequest.newBuilder(URI.create(adres + "/ihale-ekle")).header("Cookie", cerez).build();
        assertEquals(200, cerezsiz.send(form, HttpResponse.BodyHandlers.ofString()).statusCode());

        cerezsiz.send(HttpRequest.newBuilder(URI.create(adres + "/cikis")).header("Cookie", cerez)
                .POST(HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString());

        assertEquals(303, cerezsiz.send(form, HttpResponse.BodyHandlers.ofString()).statusCode());
    }

    @Test
    void apiKategoriyeVeDurumaGoreSuzer() throws Exception {
        SiteIstemcisi kurum = uye("KURUM", "kurum@test.test");
        kurum.gonder("/ihale-ekle", ihaleFormu());
        Map<String, String> yatak = ihaleFormu();
        yatak.putAll(Map.of("baslik", "Yatak Alımı", "kategori", "Hastane Mobilyası", "istenenUrun", "Hasta yatağı",
                "yayinTarihi", LocalDate.now().plusDays(5).toString(), "sonTarih", LocalDate.now().plusDays(9).toString()));
        kurum.gonder("/ihale-ekle", yatak);

        assertEquals(2, api("").size());
        assertEquals("Yatak Alımı", tekSonuc("?kategori=" + SiteIstemcisi.kodla("Hastane Mobilyası")));
        assertEquals("Yatak Alımı", tekSonuc("?durum=YAKINDA"));
        assertEquals("Serum Seti Alımı", tekSonuc("?durum=ACIK"));
        assertEquals(0, api("?durum=ACIK&kategori=" + SiteIstemcisi.kodla("Hastane Mobilyası")).size());
    }

    private JsonNode api(String sorgu) throws Exception {
        return new ObjectMapper().readTree(new SiteIstemcisi(adres).getir("/api/ihaleler" + sorgu).body());
    }

    private String tekSonuc(String sorgu) throws Exception {
        JsonNode liste = api(sorgu);
        assertEquals(1, liste.size(), sorgu);
        return liste.get(0).get("baslik").asText();
    }

    @Test
    void eksikAlanliFormlarSunucuHatasiVermez() throws Exception {
        SiteIstemcisi kurum = uye("KURUM", "kurum@test.test");
        for (String alan : ihaleFormu().keySet()) {
            Map<String, String> form = ihaleFormu();
            form.remove(alan);
            assertEquals(400, kurum.gonder("/ihale-ekle", form).statusCode(), alan + " yokken");
        }
        SiteIstemcisi firma = uye("FIRMA", "firma@test.test");
        Map<String, String> urun = Map.of("ad", "Eldiven", "kategori", "Cerrahi Malzeme", "aciklama", "Kutu");
        for (String alan : urun.keySet()) {
            Map<String, String> form = new HashMap<>(urun);
            form.remove(alan);
            assertEquals(400, firma.gonder("/urun-ekle", form).statusCode(), alan + " yokken");
        }
        assertEquals(List.of(), sunucu.hatalar());
    }

    @Test
    void kisaSifreyleUyeOlunamaz() throws Exception {
        Map<String, String> form = new HashMap<>(Map.of("rol", "FIRMA", "ad", "Test", "eposta", "f@test.test",
                "sifre", "1234567", "sehir", "Ankara", "tanitim", ""));
        SiteIstemcisi istemci = new SiteIstemcisi(adres);

        HttpResponse<String> yanit = istemci.gonder("/kayit", form);
        assertEquals(400, yanit.statusCode());
        assertTrue(yanit.body().contains("Şifre 8 ile 100 karakter arasında olmalı."));
        assertFalse(yanit.body().contains("1234567"));

        form.put("sifre", "12345678");
        assertEquals(303, istemci.gonder("/kayit", form).statusCode());
    }

    @Test
    void hataliTarihFormdaAciklanir() throws Exception {
        Map<String, String> form = ihaleFormu();
        form.put("sonTarih", LocalDate.now().minusDays(1).toString());

        HttpResponse<String> yanit = uye("KURUM", "kurum@test.test").gonder("/ihale-ekle", form);

        assertEquals(400, yanit.statusCode());
        assertTrue(yanit.body().contains("Son tarih, yayın tarihinden önce olamaz."));
    }

    /** Bu açığı AI Agent buldu: ajan-denemesi dalında yıl kontrolü silindiğinde başka hiçbir test kalmamıştı. */
    @Test
    void tarihinYili2000Ile2100ArasindaOlmali() throws Exception {
        SiteIstemcisi kurum = uye("KURUM", "kurum@test.test");
        Map<String, String> form = ihaleFormu();

        form.putAll(Map.of("yayinTarihi", "1999-12-31", "sonTarih", "2027-01-01"));
        HttpResponse<String> erken = kurum.gonder("/ihale-ekle", form);
        assertEquals(400, erken.statusCode());
        assertTrue(erken.body().contains("Tarih 2000 ile 2100 yılları arasında olmalı."));

        form.putAll(Map.of("yayinTarihi", "2027-01-01", "sonTarih", "2101-01-01"));
        assertEquals(400, kurum.gonder("/ihale-ekle", form).statusCode());

        form.putAll(Map.of("yayinTarihi", "2000-01-01", "sonTarih", "2100-12-31"));
        assertEquals(303, kurum.gonder("/ihale-ekle", form).statusCode());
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
