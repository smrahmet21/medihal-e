package com.medihale.entegrasyon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medihale.Sunucu;
import com.medihale.Veritabani;
import com.medihale.ajan.SiteIstemcisi;
import com.medihale.ajan.IlerleyenSaat;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TeklifIT {

    private static final String GIZLI = "GIZLI-7F3A";
    private static final String FIYAT = "48317.29";
    private static final String FIYAT_EKRANDA = "48.317,29";

    private final IlerleyenSaat saat = new IlerleyenSaat();
    private Sunucu sunucu;
    private SiteIstemcisi kurum;
    private SiteIstemcisi firmaA;
    private SiteIstemcisi firmaB;
    private String ihale;

    /** Bugün açılan ve 5 gün sonra biten bir ihale, aynı alanda ürünü olan iki firma. */
    @BeforeEach
    void hazirla() throws Exception {
        sunucu = new Sunucu(new Veritabani("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1"), 0, false, saat);
        sunucu.baslat();
        kurum = uye("KURUM", "Test Hastanesi");
        firmaA = firma("Alfa Medikal", "Cerrahi Malzeme");
        firmaB = firma("Beta Medikal", "Cerrahi Malzeme");
        ihale = ihaleAc(0, 5);
    }

    @AfterEach
    void durdur() {
        sunucu.close();
    }

    private SiteIstemcisi ziyaretci() {
        return new SiteIstemcisi("http://localhost:" + sunucu.port());
    }

    private SiteIstemcisi uye(String rol, String ad) throws Exception {
        SiteIstemcisi istemci = ziyaretci();
        assertEquals(303, istemci.gonder("/kayit", Map.of("rol", rol, "ad", ad, "eposta", UUID.randomUUID() + "@test.test",
                "sifre", "sifre-12345", "sehir", "Ankara", "tanitim", "")).statusCode());
        return istemci;
    }

    private SiteIstemcisi firma(String ad, String kategori) throws Exception {
        SiteIstemcisi istemci = uye("FIRMA", ad);
        assertEquals(303, istemci.gonder("/urun-ekle",
                Map.of("ad", ad + " ürünü", "kategori", kategori, "aciklama", "Test ürünü")).statusCode());
        return istemci;
    }

    private String ihaleAc(int yayin, int son) throws Exception {
        HttpResponse<String> yanit = kurum.gonder("/ihale-ekle", Map.of("baslik", "Eldiven Alımı",
                "kategori", "Cerrahi Malzeme", "istenenUrun", "Cerrahi eldiven", "miktar", "5000", "sartlar", "Steril",
                "aciklama", "Ameliyathane için eldiven alınacaktır.",
                "yayinTarihi", saat.bugun().plusDays(yayin).toString(), "sonTarih", saat.bugun().plusDays(son).toString()));
        assertEquals(303, yanit.statusCode());
        return yanit.headers().firstValue("Location").orElseThrow();
    }

    private HttpResponse<String> teklifVer(SiteIstemcisi firma, String fiyat, String aciklama) throws Exception {
        Matcher urun = Pattern.compile("<option value=\"(\\d+)\"").matcher(firma.getir(ihale).body());
        return teklifVer(firma, urun.find() ? urun.group(1) : "1", fiyat, aciklama);
    }

    private HttpResponse<String> teklifVer(SiteIstemcisi firma, String urun, String fiyat, String aciklama) throws Exception {
        return firma.gonder(ihale + "/teklif",
                Map.of("urunId", urun, "birimFiyat", fiyat, "teslimGunu", "15", "aciklama", aciklama));
    }

    private static String teklifAdresi(SiteIstemcisi firma) throws Exception {
        Matcher m = Pattern.compile("/teklif/[0-9a-f-]{36}").matcher(firma.getir("/tekliflerim").body());
        assertTrue(m.find(), "Firmanın teklifi listede yok");
        return m.group();
    }

    private static int teklifSayisi(SiteIstemcisi firma) throws Exception {
        return firma.getir("/tekliflerim").body().split("/teklif/", -1).length - 1;
    }

    private String kazananSec(SiteIstemcisi firma) throws Exception {
        String id = teklifAdresi(firma).substring("/teklif/".length());
        HttpResponse<String> yanit = kurum.gonder(ihale + "/kazanan", Map.of("teklif", id));
        return yanit.statusCode() + " " + yanit.body();
    }

    private static void sizintiYok(SiteIstemcisi kim, String... adresler) throws Exception {
        for (String adres : adresler) {
            String sayfa = kim.getir(adres).body();
            for (String gizli : List.of(GIZLI, FIYAT, FIYAT_EKRANDA)) {
                assertFalse(sayfa.contains(gizli), adres + " sayfasında " + gizli + " görünüyor");
            }
        }
    }

    @Test
    void firmaVerdigiTeklifiVeToplaminiGorur() throws Exception {
        assertEquals(303, teklifVer(firmaA, "48,50", "Kutulu teslim").statusCode());

        assertTrue(firmaA.getir(ihale).body().contains("242.500,00 TL"));
        assertTrue(firmaA.getir(teklifAdresi(firmaA)).body().contains("Kutulu teslim"));
    }

    @Test
    void ikinciGonderimVarOlanTeklifiDegistirir() throws Exception {
        teklifVer(firmaA, "50", "");
        assertEquals(303, teklifVer(firmaA, "45", "").statusCode());

        assertEquals(1, teklifSayisi(firmaA));
        String sayfa = firmaA.getir("/tekliflerim").body();
        assertTrue(sayfa.contains("45,00 TL"));
        assertFalse(sayfa.contains("50,00 TL"));
    }

    @Test
    void firmaTeklifiniGeriCekebilir() throws Exception {
        teklifVer(firmaA, "50", "");

        assertEquals(303, firmaA.gonder(ihale + "/teklif-cek", Map.of()).statusCode());
        assertEquals(0, teklifSayisi(firmaA));
        assertEquals(400, firmaA.gonder(ihale + "/teklif-cek", Map.of()).statusCode());
    }

    @Test
    void urunuOlmayanFirmaVeKurumTeklifVeremez() throws Exception {
        assertEquals(400, teklifVer(uye("FIRMA", "Ürünsüz Firma"), "50", "").statusCode());
        assertEquals(400, teklifVer(firma("Yatak Firması", "Hastane Mobilyası"), "50", "").statusCode());
        assertEquals(403, teklifVer(kurum, "50", "").statusCode());
    }

    @Test
    void firmaBaskaFirmaninUrunuyleTeklifVeremez() throws Exception {
        Matcher urun = Pattern.compile("<option value=\"(\\d+)\"").matcher(firmaA.getir(ihale).body());
        assertTrue(urun.find());

        assertEquals(400, teklifVer(firmaB, urun.group(1), "50", "").statusCode());
    }

    @Test
    void girisYapmayanGirisSayfasinaYonlenir() throws Exception {
        teklifVer(firmaA, FIYAT, GIZLI);

        assertEquals("/giris", teklifVer(ziyaretci(), "50", "").headers().firstValue("Location").orElse(""));
        assertEquals("/giris", ziyaretci().getir(teklifAdresi(firmaA)).headers().firstValue("Location").orElse(""));
    }

    @Test
    void teklifYalnizcaIhaleAcikkenVerilir() throws Exception {
        ihale = ihaleAc(1, 3);
        assertEquals(400, teklifVer(firmaA, "50", "").statusCode(), "yayından bir gün önce");
        saat.ilerlet(1);
        assertEquals(303, teklifVer(firmaA, "50", "").statusCode(), "yayın günü");
        saat.ilerlet(2);
        assertEquals(303, teklifVer(firmaA, "49", "").statusCode(), "son gün");
        saat.ilerlet(1);
        assertEquals(400, teklifVer(firmaA, "48", "").statusCode(), "son günden sonra");
        assertEquals(400, firmaA.gonder(ihale + "/teklif-cek", Map.of()).statusCode(), "kapandıktan sonra geri çekme");
        assertTrue(firmaA.getir("/tekliflerim").body().contains("49,00 TL"));
    }

    @Test
    void hataliFiyatAciklanirVeYazilanlarKorunur() throws Exception {
        HttpResponse<String> yanit = teklifVer(firmaA, "0", "Kaybolmasın");

        assertEquals(400, yanit.statusCode());
        assertTrue(yanit.body().contains("Birim fiyat 0,01 ile 10.000.000 TL arasında olmalı."));
        assertTrue(yanit.body().contains("Kaybolmasın"));
    }

    @Test
    void teklifAciklamasindakiHtmlCalistirilmaz() throws Exception {
        teklifVer(firmaA, "50", "<script>alert(1)</script>");

        assertFalse(firmaA.getir(ihale).body().contains("<script>alert"));
        assertFalse(firmaA.getir(teklifAdresi(firmaA)).body().contains("<script>alert"));
    }

    @Test
    void rakipFirmaTeklifiHicbirZamanGoremez() throws Exception {
        teklifVer(firmaA, FIYAT, GIZLI);
        String adres = teklifAdresi(firmaA);

        assertEquals(404, firmaB.getir(adres).statusCode());
        sizintiYok(firmaB, ihale, adres, "/ihaleler", "/tekliflerim", "/bildirimler", "/api/ihaleler", "/");

        saat.ilerlet(6);
        assertEquals(404, firmaB.getir(adres).statusCode());
        sizintiYok(firmaB, ihale, adres, "/ihaleler", "/tekliflerim", "/bildirimler", "/api/ihaleler", "/");
    }

    @Test
    void rakipFirmaTeklifVerildiginiAnlayamaz() throws Exception {
        List<String> adresler = List.of(ihale, "/ihaleler", "/api/ihaleler", "/tekliflerim");
        for (String adres : adresler) {
            String once = firmaB.getir(adres).body();
            teklifVer(firmaA, FIYAT, GIZLI);
            assertEquals(once, firmaB.getir(adres).body(), adres + " teklif verilince değişiyor");
            firmaA.gonder(ihale + "/teklif-cek", Map.of());
        }
    }

    @Test
    void kurumTutarlariYalnizcaKapanincaGorur() throws Exception {
        teklifVer(firmaA, FIYAT, GIZLI);
        String adres = teklifAdresi(firmaA);

        assertTrue(kurum.getir(ihale).body().contains("1 teklif verildi"));
        assertEquals(404, kurum.getir(adres).statusCode());
        sizintiYok(kurum, ihale, adres, "/ihaleler", "/api/ihaleler");
        saat.ilerlet(5);
        sizintiYok(kurum, ihale, adres);

        saat.ilerlet(1);
        assertTrue(kurum.getir(ihale).body().contains(FIYAT_EKRANDA));
        assertTrue(kurum.getir(adres).body().contains(GIZLI));
    }

    @Test
    void baskaKurumVeZiyaretciKapananTeklifleriGoremez() throws Exception {
        teklifVer(firmaA, FIYAT, GIZLI);
        String adres = teklifAdresi(firmaA);
        SiteIstemcisi baskaKurum = uye("KURUM", "Başka Hastane");
        saat.ilerlet(6);

        assertEquals(404, baskaKurum.getir(adres).statusCode());
        sizintiYok(baskaKurum, ihale, adres, "/api/ihaleler");
        sizintiYok(ziyaretci(), ihale, adres, "/api/ihaleler");
        assertFalse(baskaKurum.getir(ihale).body().contains("Gelen teklifler"));
        String id = adres.substring("/teklif/".length());
        assertEquals(400, baskaKurum.gonder(ihale + "/kazanan", Map.of("teklif", id)).statusCode());
        assertTrue(firmaA.getir("/tekliflerim").body().contains("Sonuç bekleniyor"));
    }

    @Test
    void kazananYalnizcaKapanincaVeBirKezSecilir() throws Exception {
        teklifVer(firmaA, "50", "");
        teklifVer(firmaB, "45", "");
        assertTrue(kazananSec(firmaA).startsWith("400"), "ihale açıkken seçilemez");

        saat.ilerlet(6);
        String sayfa = kurum.getir(ihale).body();
        assertTrue(sayfa.indexOf("Beta Medikal") < sayfa.indexOf("Alfa Medikal"), "ucuz teklif önce gelir");
        assertEquals(400, kurum.gonder(ihale + "/kazanan", Map.of("teklif", UUID.randomUUID().toString())).statusCode());
        assertTrue(kazananSec(firmaB).startsWith("303"));
        assertTrue(kazananSec(firmaA).startsWith("400"), "seçim değiştirilemez");
        assertTrue(firmaB.getir(ihale).body().contains("Kazandı"));
    }

    @Test
    void kaybedenKazananinAdiniVeFiyatiniOgrenmez() throws Exception {
        teklifVer(firmaA, FIYAT, GIZLI);
        teklifVer(firmaB, "60000", "");
        saat.ilerlet(6);
        assertTrue(kazananSec(firmaA).startsWith("303"));

        assertTrue(firmaA.getir("/bildirimler").body().contains("Eldiven Alımı: teklifiniz kazandı."));
        String bildirim = firmaB.getir("/bildirimler").body();
        assertTrue(bildirim.contains("Eldiven Alımı: bu ihaleyi kazanamadınız."));
        assertFalse(bildirim.contains("Alfa Medikal"));
        assertFalse(firmaB.getir(ihale).body().contains("Alfa Medikal"));
        sizintiYok(firmaB, ihale, "/bildirimler", "/tekliflerim", "/api/ihaleler");
    }

    @Test
    void bozukTeklifAdresi404Dondurur() throws Exception {
        assertEquals(404, firmaA.getir("/teklif/" + "-".repeat(36)).statusCode());
        assertEquals(404, firmaA.getir("/teklif/" + UUID.randomUUID()).statusCode());
        assertEquals(404, firmaA.gonder("/ihale/99999/teklif", Map.of("urunId", "1")).statusCode());
        assertEquals(List.of(), sunucu.hatalar());
    }
}
