package com.medihale.ajan;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medihale.Sunucu;
import com.medihale.Veritabani;
import java.io.IOException;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public class TestAjani {

    private static final int EN_AZ_SENARYO = 5;
    private static final int DENEME = 4;

    private record Sonuc(Senaryo senaryo, String beklenen, String gerceklesen, String sorun) {
    }

    private final DilModeli model;
    private final ObjectMapper json = new ObjectMapper();

    public TestAjani(DilModeli model) {
        this.model = model;
    }

    public static void main(String[] args) throws Exception {
        DilModeli model = new DilModeli(ayar("LLM_URL", "http://localhost:11434/v1"),
                ayar("LLM_MODEL", "qwen2.5:7b"), ayar("LLM_KEY", "ollama"));
        boolean basarili = new TestAjani(model).calis(Path.of("gereksinimler.md"),
                Path.of("src/test/java/com/medihale"), Path.of("target/ajan-raporu.md"));
        System.exit(basarili ? 0 : 1);
    }

    public boolean calis(Path gereksinimler, Path testler, Path rapor) throws Exception {
        String kurallar = Files.readString(gereksinimler);
        String testAdlari = String.join(", ", testAdlari(testler));

        List<Senaryo> senaryolar = senaryoUret(kurallar, testAdlari);
        List<Sonuc> sonuclar = new ArrayList<>();
        List<String> loglar;
        try (Sunucu sunucu = new Sunucu(new Veritabani("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1"), 0, false)) {
            sunucu.baslat();
            SiteIstemcisi site = new SiteIstemcisi("http://localhost:" + sunucu.port());
            HttpResponse<String> kayit = site.gonder("/kayit", Map.of("rol", "KURUM", "ad", "Ajan Hastanesi",
                    "eposta", "ajan@test.test", "sifre", UUID.randomUUID().toString(), "sehir", "Ankara", "tanitim", ""));
            if (kayit.statusCode() != 303) {
                throw new IOException("Ajan siteye üye olamadı: " + kayit.statusCode());
            }
            for (Senaryo s : senaryolar) {
                sonuclar.add(dene(site, s));
            }
            loglar = sunucu.hatalar();
        }

        long hatali = sonuclar.stream().filter(s -> !s.sorun().isEmpty()).count();
        boolean basarili = hatali == 0 && senaryolar.size() >= EN_AZ_SENARYO;
        String metin = raporYaz(sonuclar, hatali, basarili, loglar,
                hatali == 0 ? "" : hataNedeni(kurallar, sonuclar, loglar), testOnerisi(kurallar, testAdlari, sonuclar));
        Files.createDirectories(rapor.toAbsolutePath().getParent());
        Files.writeString(rapor, metin);
        System.out.println(metin);
        return basarili;
    }

    private List<Senaryo> senaryoUret(String kurallar, String testAdlari) throws InterruptedException {
        String gorev = """
                Sen deneyimli bir yazılım test uzmanısın. İhale ekleme formu için birbirinden farklı 10 test senaryosu üret.
                Alanlara gerçek değerler yaz; "Başlık" veya "Açıklama" gibi yer tutucular kullanma.
                Her senaryo farklı bir gereksinimi veya sınırı denesin: olağan bir ihale, aynı gün başlayıp biten ihale,
                çok kısa başlık, çok kısa açıklama, listede olmayan kategori, son tarihi yayın tarihinden önce olan ihale,
                başlığında HTML olan ihale, açıklamasında SQL olan ihale, başka kategorinin ürününü isteyen ihale,
                miktarı 0 olan ihale. Denenen kural dışındaki alanlar kurallara uygun olsun. "istenenUrun" değerini,
                gereksinimlerde seçtiğin kategorinin yanında yazan ürünlerden harfi harfine kopyala.
                "beklenen" alanını gereksinimlere göre belirle: kurala uyuyorsa KABUL, uymuyorsa RED.
                Yalnızca şu biçimde JSON döndür:
                {"senaryolar":[{"ad":"Olağan ihale","baslik":"Hasta Monitörü Alımı","kategori":"Tıbbi Cihaz",
                "istenenUrun":"Hasta monitörü","miktar":"10","aciklama":"Yoğun bakım için 10 adet monitör alınacaktır.","yayinTarihi":"2027-03-01",
                "sonTarih":"2027-03-15","beklenen":"KABUL"}]}""";
        String girdi = "Bugün: " + LocalDate.now() + "\n\nGereksinimler:\n" + kurallar
                + "\n\nZaten var olan testler: " + testAdlari;
        Map<String, Senaryo> hepsi = new LinkedHashMap<>();
        for (int i = 1; i <= DENEME && !yeterli(hepsi); i++) {
            try {
                for (JsonNode n : json.readTree(model.sor(gorev, girdi, true)).path("senaryolar")) {
                    Senaryo s = new Senaryo(alan(n, "ad"), alan(n, "baslik"), alan(n, "kategori"),
                            alan(n, "istenenUrun"), alan(n, "miktar"), alan(n, "aciklama"), alan(n, "yayinTarihi"), alan(n, "sonTarih"), alan(n, "beklenen"));
                    hepsi.putIfAbsent(s.form().toString(), s);
                }
            } catch (JsonProcessingException e) {
                System.out.println(i + ". denemede model geçerli JSON üretmedi");
            } catch (IOException e) {
                System.out.println(i + ". denemede modele ulaşılamadı: " + e.getMessage());
                Thread.sleep(3000);
            }
        }
        return List.copyOf(hepsi.values());
    }

    private static boolean yeterli(Map<String, Senaryo> senaryolar) {
        long kabul = senaryolar.values().stream().filter(KuralHakemi::kabulEdilmeli).count();
        return senaryolar.size() >= EN_AZ_SENARYO && kabul > 0 && kabul < senaryolar.size();
    }

    private Sonuc dene(SiteIstemcisi site, Senaryo s) throws IOException, InterruptedException {
        String beklenen = KuralHakemi.kabulEdilmeli(s) ? "KABUL" : "RED";
        HttpResponse<String> yanit = site.gonder("/ihale-ekle", s.form());
        String gerceklesen = switch (yanit.statusCode()) {
            case 303 -> "KABUL";
            case 400 -> "RED";
            default -> "HTTP " + yanit.statusCode();
        };
        String sorun = "";
        if (!gerceklesen.equals(beklenen)) {
            sorun = "Gereksinime göre " + beklenen + " olmalıydı";
        } else if (gerceklesen.equals("KABUL")) {
            String sayfa = site.getir(yanit.headers().firstValue("Location").orElse("/")).body();
            String baslik = s.baslik().strip();
            if (hamHtmlVar(sayfa, baslik) || hamHtmlVar(sayfa, s.aciklama().strip())) {
                sorun = "Formdaki HTML sayfada olduğu gibi çalışıyor";
            } else if (site.getir("/ihaleler?q=" + SiteIstemcisi.kodla(baslik)).body().contains(">0 ihale bulundu")) {
                sorun = "Eklenen ihale aramada bulunamadı";
            }
        }
        return new Sonuc(s, beklenen, gerceklesen, sorun);
    }

    private static boolean hamHtmlVar(String sayfa, String metin) {
        return metin.contains("<") && sayfa.contains(metin);
    }

    private String hataNedeni(String kurallar, List<Sonuc> sonuclar, List<String> loglar) throws InterruptedException {
        StringBuilder girdi = new StringBuilder("Gereksinimler:\n" + kurallar + "\n\nBaşarısız senaryolar:\n");
        sonuclar.stream().filter(s -> !s.sorun().isEmpty()).forEach(s -> girdi.append("- ").append(s.senaryo().form())
                .append(" -> site: ").append(s.gerceklesen()).append(", sorun: ").append(s.sorun()).append('\n'));
        girdi.append("\nSunucu hata kayıtları: ").append(loglar.isEmpty() ? "yok" : String.join("; ", loglar));
        return sorVeyaAcikla("""
                Sen bir yazılım test uzmanısın. Başarısız senaryoların olası nedenini Türkçe ve en fazla 100 kelimeyle açıkla.
                Yalnızca verilen bilgileri kullan.""", girdi.toString());
    }

    private String testOnerisi(String kurallar, String testAdlari, List<Sonuc> sonuclar) throws InterruptedException {
        String denenen = String.join(", ", sonuclar.stream().map(s -> s.senaryo().ad()).toList());
        return sorVeyaAcikla("""
                Sen bir yazılım test uzmanısın. İhale ekleme formu için en fazla 3 yeni test durumu öner.
                Zaten kapsanan bir durumu ya da benzerini önerme. Her öneriyi Türkçe, tek cümlelik bir madde olarak yaz.
                Sonuçlar hakkında yorum yapma.""",
                "Gereksinimler:\n" + kurallar + "\n\nZaten kapsanan durumlar: " + testAdlari + ", " + denenen);
    }

    private String sorVeyaAcikla(String gorev, String girdi) throws InterruptedException {
        try {
            return model.sor(gorev, girdi, false).strip();
        } catch (IOException e) {
            return "Model yanıt veremedi: " + e.getMessage();
        }
    }

    private String raporYaz(List<Sonuc> sonuclar, long hatali, boolean basarili, List<String> loglar,
                            String neden, String oneri) {
        StringBuilder r = new StringBuilder("# AI Agent test raporu\n\n");
        r.append("**Sonuç: ").append(basarili ? "BAŞARILI" : "BAŞARISIZ").append("**\n\n");
        r.append("Model: ").append(model.model()).append(". Çalıştırılan senaryo: ").append(sonuclar.size())
                .append(". Bulunan hata: ").append(hatali).append(".\n\n");
        if (sonuclar.size() < EN_AZ_SENARYO) {
            r.append("Model yeterli senaryo üretemedi (en az ").append(EN_AZ_SENARYO).append(" gerekli).\n\n");
        }
        r.append("| Senaryo | Başlık | Kategori | Ürün ve miktar | Açıklama | Tarihler | Gereksinim | Site | Modelin tahmini | Sorun |\n|---|---|---|---|---|---|---|---|---|---|\n");
        for (Sonuc s : sonuclar) {
            Senaryo t = s.senaryo();
            r.append("| ").append(hucre(t.ad())).append(" | ").append(hucre(t.baslik())).append(" | ")
                    .append(hucre(t.kategori())).append(" | ").append(hucre(t.istenenUrun() + ", " + t.miktar()))
                    .append(" | ").append(hucre(t.aciklama())).append(" | ")
                    .append(hucre(t.yayinTarihi() + " / " + t.sonTarih())).append(" | ").append(s.beklenen()).append(" | ")
                    .append(s.gerceklesen()).append(" | ").append(hucre(t.modelBeklentisi())).append(" | ")
                    .append(s.sorun().isEmpty() ? "-" : s.sorun()).append(" |\n");
        }
        if (!loglar.isEmpty()) {
            r.append("\n## Sunucu hata kayıtları\n\n");
            loglar.forEach(l -> r.append("- ").append(hucre(l)).append('\n'));
        }
        if (!neden.isEmpty()) {
            r.append("\n## Modele göre olası neden\n\n").append(neden).append('\n');
        }
        return r.append("\n## Modelin yeni test önerileri\n\nBu öneriler modelindir, uygulamadan önce kontrol edilmelidir.\n\n")
                .append(oneri).append('\n').toString();
    }

    private static List<String> testAdlari(Path klasor) throws IOException {
        List<String> adlar = new ArrayList<>();
        try (Stream<Path> dosyalar = Files.walk(klasor)) {
            for (Path p : dosyalar.filter(d -> d.toString().endsWith(".java")).sorted().toList()) {
                Matcher m = Pattern.compile("@Test\\s+void (\\w+)").matcher(Files.readString(p));
                while (m.find()) {
                    adlar.add(m.group(1));
                }
            }
        }
        return adlar;
    }

    private static String hucre(String metin) {
        String tek = metin.replaceAll("\\s+", " ").replace("|", "\\|").replace("<", "&lt;");
        return tek.length() > 70 ? tek.substring(0, 70) + "..." : tek;
    }

    private static String alan(JsonNode n, String ad) {
        return n.path(ad).asText("");
    }

    private static String ayar(String ad, String varsayilan) {
        String deger = System.getenv(ad);
        return deger == null || deger.isBlank() ? varsayilan : deger;
    }
}
