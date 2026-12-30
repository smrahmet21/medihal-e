package com.medihale.ajan;

import com.medihale.Sunucu;
import com.medihale.Veritabani;
import com.medihale.ajan.KesifDongusu.Kesif;
import java.io.IOException;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Gereksinimleri okur, modele senaryo ürettirir, sitede dener ve raporlar. Kararı hakemler verir. */
public class TestAjani {

    /** Bundan az kural deneyen ajan "hata yok" diyemez, aşama kalır. */
    static final int EN_AZ_IHALE_KURALI = 5;
    static final int EN_AZ_TEKLIF_KURALI = 3;

    private final DilModeli model;

    public TestAjani(DilModeli model) {
        this.model = model;
    }

    public static void main(String[] args) throws Exception {
        DilModeli model = new DilModeli(ayar("LLM_URL", "http://localhost:11434/v1"),
                ayar("LLM_MODEL", "qwen2.5:7b"), ayar("LLM_KEY", "ollama"));
        boolean basarili = new TestAjani(model).calis(Path.of("."), Path.of("target/ajan-raporu.md"));
        System.exit(basarili ? 0 : 1);
    }

    /** Proje klasöründeki gereksinimleri ve testleri okur, raporu yazar. Hata bulunmadıysa true döner. */
    public boolean calis(Path proje, Path rapor) throws IOException, InterruptedException {
        Gereksinimler ihaleKurallari = Gereksinimler.oku(proje.resolve("gereksinimler.md"));
        Gereksinimler teklifKurallari = Gereksinimler.oku(proje.resolve("teklif-gereksinimleri.md"));
        String testler = String.join(", ", testAdlari(proje.resolve("src/test/java/com/medihale")));

        Kesif<IhaleAlani.Deneme> ihale;
        try (Sunucu sunucu = new Sunucu(new Veritabani("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1"), 0, false)) {
            sunucu.baslat();
            IhaleAlani alan = new IhaleAlani(ihaleKurallari, kurumOturumu(sunucu.port()), sunucu::hatalar);
            ihale = new KesifDongusu<>(model, alan, "Bugün: " + LocalDate.now()).calistir();
        }
        Kesif<TeklifAlani.Deneme> teklif = new KesifDongusu<>(model, new TeklifAlani(teklifKurallari), "").calistir();

        AjanRaporu r = new AjanRaporu(model.model(), ihaleKurallari, ihale, teklifKurallari, teklif);
        String neden = r.hataVar() ? hataNedeni(proje, r) : "";
        String metin = r.yaz(neden, testOnerisi(ihaleKurallari, teklifKurallari, testler));
        Files.createDirectories(rapor.toAbsolutePath().getParent());
        Files.writeString(rapor, metin);
        System.out.println(metin);
        return r.basarili();
    }

    private static SiteIstemcisi kurumOturumu(int port) throws IOException, InterruptedException {
        SiteIstemcisi site = new SiteIstemcisi("http://localhost:" + port);
        HttpResponse<String> kayit = site.gonder("/kayit", Map.of("rol", "KURUM", "ad", "Ajan Hastanesi",
                "eposta", "ajan@test.test", "sifre", UUID.randomUUID().toString(), "sehir", "Ankara", "tanitim", ""));
        if (kayit.statusCode() != 303) {
            throw new IOException("Ajan siteye üye olamadı: " + kayit.statusCode());
        }
        return site;
    }

    private String hataNedeni(Path proje, AjanRaporu r) throws IOException, InterruptedException {
        return sorVeyaAcikla("""
                Sen bir yazılım test uzmanısın. Test ajanının bulduğu hataları ve logları inceliyorsun.
                Her farklı hata için Türkçe ve kısaca şunları yaz: bozulan kural, olası neden, önce bakılacak dosya.
                Aynı nedenden kaynaklanan hataları birleştir. Yalnızca verilen bilgileri kullan, dosyayı listeden seç.""",
                "Bulunan hatalar:\n" + r.hataDokumu() + "\nKaynak dosyalar: " + kaynakDosyalar(proje));
    }

    private String testOnerisi(Gereksinimler ihale, Gereksinimler teklif, String testler) throws InterruptedException {
        return sorVeyaAcikla("""
                Sen bir yazılım test uzmanısın. Gereksinimleri var olan testlerin adlarıyla karşılaştır.
                Adına bakınca hiçbir testin denemediği en fazla 3 kural veya sınır bul. Her biri için Türkçe, tek cümlelik bir
                madde yaz: kural numarası ve eklenmesi gereken test. Zaten denenen bir durumu önerme.""",
                "Gereksinimler:\n" + ihale.metin() + "\n" + teklif.metin() + "\nVar olan testler: " + testler);
    }

    private String sorVeyaAcikla(String gorev, String girdi) throws InterruptedException {
        try {
            return model.sor(gorev, girdi, null).strip();
        } catch (IOException e) {
            return "Model yanıt veremedi: " + e.getMessage();
        }
    }

    private static String kaynakDosyalar(Path proje) throws IOException {
        try (Stream<Path> dosyalar = Files.list(proje.resolve("src/main/java/com/medihale"))) {
            return dosyalar.map(d -> d.getFileName().toString()).filter(d -> d.endsWith(".java")).sorted()
                    .collect(Collectors.joining(", "));
        }
    }

    /** Ajanın kendi testleri uygulamayı denemediği için listeye girmez. */
    static List<String> testAdlari(Path klasor) throws IOException {
        List<String> adlar = new ArrayList<>();
        try (Stream<Path> dosyalar = Files.walk(klasor)) {
            for (Path p : dosyalar.filter(d -> d.toString().endsWith(".java") && !d.getParent().endsWith("ajan"))
                    .sorted().toList()) {
                Matcher m = Pattern.compile("@Test\\s+void (\\w+)").matcher(Files.readString(p));
                while (m.find()) {
                    adlar.add(m.group(1));
                }
            }
        }
        return adlar;
    }

    private static String ayar(String ad, String varsayilan) {
        String deger = System.getenv(ad);
        return deger == null || deger.isBlank() ? varsayilan : deger;
    }
}
