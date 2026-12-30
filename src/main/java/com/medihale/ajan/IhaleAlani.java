package com.medihale.ajan;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** İhale ekleme formunu dener. */
final class IhaleAlani implements DenemeAlani<Senaryo, IhaleAlani.Deneme> {

    /** Bozulmaz, kurallara uyan bir ihaleyle denenir. */
    private static final Set<String> UYARAK_DENENEN = Set.of("G6", "G7");
    private static final Pattern SAYFADAKI_HATA = Pattern.compile("id=\"hata\"[^>]*>([^<]*)<");
    /** Model yalnızca bundan farklı alanları yazar; yanıt kısalır ve istemeden ikinci bir kural bozulmaz. */
    static final Map<String, String> ORNEK_IHALE = Map.of("baslik", "Hasta Monitörü Alımı", "kategori", "Tıbbi Cihaz",
            "istenenUrun", "Hasta monitörü", "miktar", "10", "aciklama", "Yoğun bakım için monitör alınacaktır.",
            "yayinTarihi", "2027-03-01", "sonTarih", "2027-03-15");

    record Deneme(Senaryo senaryo, List<String> ihlaller, int httpKodu, String gerceklesen, String sayfadakiMesaj,
                  List<String> sunucuHatalari, String sorun) {

        String beklenen() {
            return ihlaller.isEmpty() ? "KABUL" : "RED";
        }

        boolean modelDogruTahminEtti() {
            return beklenen().equalsIgnoreCase(senaryo.modelBeklentisi().strip());
        }
    }

    private final Gereksinimler gereksinimler;
    private final SiteIstemcisi site;
    private final Supplier<List<String>> sunucuHatalari;

    /** Site istemcisi, kurum hesabıyla giriş yapmış olmalıdır. */
    IhaleAlani(Gereksinimler gereksinimler, SiteIstemcisi site, Supplier<List<String>> sunucuHatalari) {
        this.gereksinimler = gereksinimler;
        this.site = site;
        this.sunucuHatalari = sunucuHatalari;
    }

    @Override
    public String gorev() {
        return """
                Sen bir yazılım test ajanısın. Bir sitenin ihale ekleme formunu, verilen gereksinimlere göre deniyorsun.
                Hangi değerleri deneyeceğine gereksinimleri okuyarak kendin karar ver.
                Bütün kurallara uyan örnek ihale:
                {"baslik":"%s","kategori":"%s","istenenUrun":"%s","miktar":"%s","aciklama":"%s","yayinTarihi":"%s","sonTarih":"%s"}
                Kurallar:
                - Her senaryoda örnek ihalenin yalnızca değiştirdiğin alanlarını yaz. Yazmadığın alanlar örnekteki gibi kalır.
                - Bir kuralı bozman istenirse yalnızca o kuralı boz.
                - Kural bir sınır koyuyorsa sınırı açıkça aşan bir değer seç.
                - Uzun metin yazamazsın. Uzunluk kuralını üst sınırdan değil, alt sınırın altında kalan çok kısa bir metinle boz.
                - Zorunlu alan kuralını alanı "" yazarak, biçim kuralını değeri başka biçimde yazarak bozabilirsin.
                - Bozduğun alanı mutlaka yaz. Hiç alan yazmazsan örnek ihale olduğu gibi gönderilir.
                - Alanlara gerçekçi değerler yaz, yer tutucu kullanma.
                - "gereksinim" denediğin kuralın numarası, "neden" bu değeri niçin seçtiğindir, en fazla 10 kelime.
                - "beklenen": site gereksinimlere göre ihaleyi kabul etmeliyse KABUL, etmemeliyse RED.
                Yalnızca şu biçimde JSON döndür, istenen her kural için bir senaryo yaz:
                {"senaryolar":{"G7":{"gereksinim":"G7","neden":"Kurallara uyan ihale kabul edilmeli","ad":"Sedye alımı",
                "baslik":"Sedye Alımı","kategori":"Hastane Mobilyası","istenenUrun":"Sedye","beklenen":"KABUL"}}}"""
                .formatted(Stream.of("baslik", "kategori", "istenenUrun", "miktar", "aciklama", "yayinTarihi", "sonTarih")
                        .map(ORNEK_IHALE::get).toArray());
    }

    @Override
    public String senaryoSemasi() {
        // maxLength olmadan model bir alanı durmadan uzatıp yanıtı yarım bırakabiliyor.
        return """
                {"type":"object","properties":{"neden":{"type":"string","maxLength":100},"ad":{"type":"string","maxLength":50},
                "baslik":{"type":"string","maxLength":60},"kategori":{"type":"string","maxLength":30},
                "istenenUrun":{"type":"string","maxLength":30},"miktar":{"type":"string","maxLength":12},
                "aciklama":{"type":"string","maxLength":100},"yayinTarihi":{"type":"string","maxLength":12},
                "sonTarih":{"type":"string","maxLength":12},"beklenen":{"type":"string","enum":["KABUL","RED"]}},
                "required":["neden","ad","beklenen"]}""";
    }

    @Override
    public Gereksinimler gereksinimler() {
        return gereksinimler;
    }

    @Override
    public String istek(Set<String> eksik) {
        String boz = eksik.stream().filter(k -> !UYARAK_DENENEN.contains(k)).collect(Collectors.joining(", "));
        String uy = eksik.stream().filter(UYARAK_DENENEN::contains).collect(Collectors.joining(", "));
        return "İstenen senaryolar:\n"
                + (boz.isEmpty() ? "" : "- Sitenin reddetmesi gereken, şu kuralların her biri için yalnızca o kuralı bozan bir senaryo: "
                + boz + "\n")
                + (uy.isEmpty() ? "" : "- Şu kuralların her biri için, bütün kurallara uyan ve o kuralı deneyen bir senaryo: "
                + uy + "\n");
    }

    @Override
    public Senaryo ayikla(JsonNode n) {
        return n.has("gereksinim") ? Senaryo.oku(n, ORNEK_IHALE) : null;
    }

    @Override
    public String anahtar(Senaryo s) {
        return s.form().toString();
    }

    @Override
    public Deneme dene(Senaryo s) throws IOException, InterruptedException {
        int oncekiHata = sunucuHatalari.get().size();
        HttpResponse<String> yanit = site.gonder("/ihale-ekle", s.form());
        List<String> ihlaller = KuralHakemi.ihlaller(s);
        String beklenen = ihlaller.isEmpty() ? "KABUL" : "RED";
        String gerceklesen = switch (yanit.statusCode()) {
            case 303 -> "KABUL";
            case 400 -> "RED";
            default -> "HTTP " + yanit.statusCode();
        };
        String sorun = "";
        if (!gerceklesen.equals(beklenen)) {
            sorun = ihlaller.isEmpty() ? "Kurallara uyuyor, KABUL olmalıydı"
                    : String.join(", ", ihlaller) + " kuralına göre RED olmalıydı";
        } else if (gerceklesen.equals("KABUL")) {
            sorun = kabulSonrasi(s, yanit.headers().firstValue("Location").orElse("/"));
        }
        List<String> hatalar = sunucuHatalari.get();
        List<String> yeniHatalar = List.copyOf(hatalar.subList(oncekiHata, hatalar.size()));
        if (sorun.isEmpty() && !yeniHatalar.isEmpty()) {
            sorun = "Sunucu hata verdi";
        }
        Matcher m = SAYFADAKI_HATA.matcher(yanit.body());
        return new Deneme(s, ihlaller, yanit.statusCode(), gerceklesen, m.find() ? m.group(1) : "", yeniHatalar, sorun);
    }

    private String kabulSonrasi(Senaryo s, String adres) throws IOException, InterruptedException {
        String sayfa = site.getir(adres).body();
        String baslik = s.baslik().strip();
        if (hamHtmlVar(sayfa, baslik) || hamHtmlVar(sayfa, s.aciklama().strip())) {
            return "G6: Formdaki HTML sayfada olduğu gibi çalışıyor";
        }
        String arama = site.getir("/ihaleler?q=" + SiteIstemcisi.kodla(baslik)).body();
        return arama.contains("href=\"" + adres + "\"") ? "" : "G7: Eklenen ihale aramada bulunamadı";
    }

    private static boolean hamHtmlVar(String sayfa, String metin) {
        return metin.contains("<") && sayfa.contains(metin);
    }

    @Override
    public Set<String> denenen(Deneme d) {
        return KuralHakemi.denenen(d.senaryo());
    }

    @Override
    public String geriBildirim(Collection<Deneme> denemeler, Set<String> eksik) {
        return denemeler.stream().filter(d -> eksik.contains(d.senaryo().gereksinim()))
                .map(d -> "- " + d.senaryo().gereksinim() + " denenmiş sayılmadı. Değiştirilen alanlar: "
                        + degisenler(d.senaryo()) + ". Neden: " + nedenSayilmadi(d) + " Kuralın kendisi: "
                        + gereksinimler.kurallar().get(d.senaryo().gereksinim()) + "\n").collect(Collectors.joining());
    }

    private static Map<String, String> degisenler(Senaryo s) {
        Map<String, String> alanlar = s.form();
        alanlar.entrySet().removeIf(a -> a.getValue().equals(ORNEK_IHALE.get(a.getKey())));
        return alanlar;
    }

    private static String nedenSayilmadi(Deneme d) {
        if (d.ihlaller().isEmpty()) {
            return d.senaryo().gereksinim().equals("G6") ? "başlıkta veya açıklamada HTML etiketi yok."
                    : "hiçbir kuralı bozmuyor. Başlık " + d.senaryo().baslik().strip().length() + ", açıklama "
                    + d.senaryo().aciklama().strip().length() + " karakter, yayın tarihi " + d.senaryo().yayinTarihi()
                    + ", son tarih " + d.senaryo().sonTarih() + ". Site bu ihaleyi reddetmeliydi, daha açık bir ihlal seç.";
        }
        Set<String> bozulan = new TreeSet<>(d.ihlaller());
        if (UYARAK_DENENEN.contains(d.senaryo().gereksinim())) {
            return "bütün kurallara uyması gerekirken şunu bozuyor: " + String.join(", ", bozulan) + ".";
        }
        return bozulan.contains(d.senaryo().gereksinim()) && bozulan.size() > 1
                ? "aynı anda birden çok kuralı bozuyor: " + String.join(", ", bozulan) + "."
                : "bu kuralı değil şunu bozuyor: " + String.join(", ", bozulan) + ".";
    }
}
