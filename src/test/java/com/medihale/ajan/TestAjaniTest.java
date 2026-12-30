package com.medihale.ajan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Gerçek model gerektirmez: modelin yerine hazır yanıtlar, sitenin yerine gerçek uygulama kullanılır. */
class TestAjaniTest {

    private static final String TEKLIFLER = """
            {"senaryolar":[
            {"gereksinim":"G14","ad":"Rakip okur","adimlar":[{"kim":"firmaA","islem":"teklif_ver","birimFiyat":"48.50"},
              {"kim":"firmaB","islem":"teklif_oku","kimin":"firmaA"}]},
            {"gereksinim":"G15","ad":"Kurum erken okur","adimlar":[{"kim":"firmaA","islem":"teklif_ver","birimFiyat":"50"},
              {"kim":"kurum","islem":"teklif_oku","kimin":"firmaA"},{"kim":"firmaA","islem":"hesap_sil"}]},
            {"gereksinim":"G16","ad":"Kazanan seçilir","adimlar":[{"kim":"firmaA","islem":"teklif_ver","birimFiyat":"50"},
              {"kim":"firmaB","islem":"teklif_ver","birimFiyat":"45"},{"islem":"gun_ilerlet","gun":6},
              {"kim":"kurum","islem":"kazanan_sec","kimin":"firmaB"}]}]}""";

    @TempDir
    Path klasor;

    private final SahteModel model = new SahteModel();

    private static String senaryolar(Senaryo... liste) {
        return Arrays.stream(liste).map(s -> {
            Map<String, String> alanlar = new LinkedHashMap<>(s.form());
            alanlar.putAll(Map.of("ad", s.ad(), "gereksinim", s.gereksinim(), "beklenen", s.modelBeklentisi()));
            try {
                return new ObjectMapper().writeValueAsString(alanlar);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }).collect(Collectors.joining(",", "{\"senaryolar\":[", "]}"));
    }

    private static Senaryo senaryo(String... degisen) {
        return KuralHakemiTest.senaryo(degisen);
    }

    /** G8 bilerek yok: yıl kuralını yalnızca gerçek modelle çalışan ajan dener. */
    private static String altiSenaryo() {
        return senaryolar(senaryo("baslik", "<b>Eldiven</b> Alımı"), senaryo("baslik", "ab"), senaryo("aciklama", "kısa"),
                senaryo("kategori", "Gıda"), senaryo("sonTarih", "15.03.2027"), senaryo("sonTarih", "2027-02-01"));
    }

    private String rapor() throws Exception {
        return Files.readString(klasor.resolve("rapor.md"));
    }

    private boolean calistir() throws Exception {
        return new TestAjani(model).calis(Path.of("."), klasor.resolve("rapor.md"));
    }

    @Test
    void gecerliSenaryolarlaBasariliBiterVeRaporYazar() throws Exception {
        model.ihaleYanitlari.add(altiSenaryo());
        model.teklifYanitlari.add(TEKLIFLER);

        assertTrue(calistir());

        String rapor = rapor();
        assertTrue(rapor.contains("**Sonuç: BAŞARILI**"), rapor);
        assertTrue(rapor.contains("| İhale formu | 6 | 3 | 7 / 9 | 0 |"), rapor);
        assertTrue(rapor.contains("| Teklif gizliliği | 3 | 3 | 3 / 7 | 0 |"), rapor);
        assertTrue(rapor.contains("6 senaryonun 1 tanesinde sonucu doğru tahmin etti"), rapor);
        assertFalse(rapor.contains("## Olası neden"));
    }

    @Test
    void bozukJsonGelinceYenidenDener() throws Exception {
        model.ihaleYanitlari.addAll(List.of("{bozuk", "{\"senaryolar\":[]}", altiSenaryo()));
        model.teklifYanitlari.add(TEKLIFLER);

        assertTrue(calistir());
        assertTrue(rapor().contains("| İhale formu | 6 |"));
    }

    @Test
    void modelinYazmadigiAlanlarOrnekIhaledenGelir() throws Exception {
        Senaryo s = Senaryo.oku(new ObjectMapper().readTree("{\"gereksinim\":\"G4\",\"sonTarih\":\"\",\"miktar\":5}"),
                IhaleAlani.ORNEK_IHALE);

        assertEquals("", s.sonTarih());
        assertEquals("5", s.miktar());
        assertEquals("Hasta Monitörü Alımı", s.baslik());
        assertEquals(List.of("G4"), KuralHakemi.ihlaller(s));
    }

    @Test
    void modelSenaryoUretemezseBasarisizBiter() throws Exception {
        assertFalse(calistir());

        assertTrue(rapor().contains("**Sonuç: BAŞARISIZ**"));
        assertTrue(rapor().contains("Ajan yeterli kuralı deneyemedi"));
    }

    @Test
    void cokSenaryoYazipAzKuralDeneyenAjanBasarisizBiter() throws Exception {
        model.ihaleYanitlari.add(senaryolar(senaryo("miktar", "1"), senaryo("miktar", "2"), senaryo("miktar", "3"),
                senaryo("miktar", "4"), senaryo("miktar", "5"), senaryo("baslik", "ab")));
        model.teklifYanitlari.add(TEKLIFLER);

        assertFalse(calistir());
        assertTrue(rapor().contains("| İhale formu | 6 | 3 | 2 / 9 | 0 |"), rapor());
    }

    @Test
    void denenmeyenKuralIcinGeriBildirimleIkinciTurBaslar() throws Exception {
        model.ihaleYanitlari.add(senaryolar(senaryo(), senaryo("baslik", "ab"), senaryo("aciklama", "kısa"),
                senaryo("kategori", "Gıda"), new Senaryo("Yanlış hedef", "G5", "", "ab", "Laboratuvar", "Kan alma tüpü", "5",
                        "Laboratuvar için tüp alınacaktır.", "2027-03-02", "2027-03-01", "RED")));
        model.ihaleYanitlari.add(senaryolar(senaryo("sonTarih", "2027-02-01")));
        model.teklifYanitlari.add(TEKLIFLER);

        assertTrue(calistir());

        String ikinciIstek = model.ihaleIstekleri.get(1);
        assertTrue(ikinciIstek.contains("yalnızca o kuralı bozan bir senaryo: G4, G5, G8, G9\n"), ikinciIstek);
        assertTrue(ikinciIstek.contains("aynı anda birden çok kuralı bozuyor: G1, G5."), ikinciIstek);
        assertTrue(rapor().contains("| 2 | G4, G5, G6, G8, G9 | 1 | G5 |"), rapor());
        assertEquals("[\"G4\",\"G5\",\"G6\",\"G8\",\"G9\"]",
                model.ihaleSemalari.get(1).at("/properties/senaryolar/required").toString());
    }

    @Test
    void ucTurdaDenenemeyenKuralUyariOlarakYazilirAmaHataSayilmaz() throws Exception {
        model.ihaleYanitlari.add(altiSenaryo());
        model.teklifYanitlari.add(TEKLIFLER);

        assertTrue(calistir());

        assertTrue(rapor().contains("**Uyarı:** Ajan 3 turda şu kuralları deneyemedi: G8, G9."), rapor());
    }

    @Test
    void listedeOlmayanIslemAtlanirVeRaporaYazilir() throws Exception {
        model.ihaleYanitlari.add(altiSenaryo());
        model.teklifYanitlari.add(TEKLIFLER);

        assertTrue(calistir());

        assertTrue(rapor().contains("firmaA: hesap_sil (atlandı: bilinmeyen işlem)"), rapor());
    }

    @Test
    void herSeyiKabulEdenSitedeHataBulur() throws Exception {
        HttpServer gevsekSite = HttpServer.create(new InetSocketAddress(0), 0);
        gevsekSite.createContext("/", x -> {
            x.getResponseHeaders().set("Location", "/ihale/1");
            x.sendResponseHeaders(303, -1);
            x.close();
        });
        gevsekSite.start();
        try {
            IhaleAlani alan = new IhaleAlani(Gereksinimler.oku(Path.of("gereksinimler.md")),
                    new SiteIstemcisi("http://localhost:" + gevsekSite.getAddress().getPort()), List::of);

            assertEquals("G1 kuralına göre RED olmalıydı", alan.dene(senaryo("baslik", "ab")).sorun());
            assertEquals("G8 kuralına göre RED olmalıydı", alan.dene(senaryo("sonTarih", "2101-01-01")).sorun());
            assertEquals("G7: Eklenen ihale aramada bulunamadı", alan.dene(senaryo()).sorun());
        } finally {
            gevsekSite.stop(0);
        }
    }

    @Test
    void ajaninKendiTestleriVarOlanTestlereKatilmaz() throws Exception {
        List<String> adlar = TestAjani.testAdlari(Path.of("src/test/java/com/medihale"));

        assertTrue(adlar.contains("rakipFirmaTeklifiHicbirZamanGoremez"));
        assertFalse(adlar.contains("ajaninKendiTestleriVarOlanTestlereKatilmaz"));
    }
}
