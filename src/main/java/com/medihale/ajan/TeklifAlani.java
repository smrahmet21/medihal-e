package com.medihale.ajan;

import com.fasterxml.jackson.databind.JsonNode;
import com.medihale.Sunucu;
import com.medihale.Veritabani;
import com.medihale.ajan.TeklifSenaryosu.Adim;
import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Kapalı teklif sistemini rakip firmalar, kurumlar ve ziyaretçi gibi davranarak zorlar. */
final class TeklifAlani implements DenemeAlani<TeklifSenaryosu, TeklifAlani.Deneme> {

    private static final int EN_COK_ADIM = 6;
    private static final Set<String> ISLEMLER = Set.of("teklif_ver", "teklif_degistir", "teklif_geri_cek", "teklif_oku",
            "ihale_oku", "kazanan_sec", "gun_ilerlet");
    private static final Pattern TEKLIF_ADRESI = Pattern.compile("/teklif/[0-9a-f-]{36}");

    record AdimSonucu(Adim adim, String beklenen, String gerceklesen, String sorun) {

        boolean atlandi() {
            return gerceklesen.startsWith("atlandı");
        }
    }

    record Deneme(TeklifSenaryosu senaryo, List<AdimSonucu> adimlar, Set<String> denenen, List<String> sizintilar,
                  List<String> sunucuHatalari) {

        List<String> sorunlar() {
            List<String> hepsi = new ArrayList<>(sizintilar);
            adimlar.stream().filter(a -> !a.sorun().isEmpty()).forEach(a -> hepsi.add(a.adim() + " -> " + a.sorun()));
            sunucuHatalari.forEach(h -> hepsi.add("Sunucu hata verdi: " + h));
            return hepsi;
        }
    }

    /** Senaryonun çalıştığı site. Testler araya bilerek bozulmuş bir site koyabilir. */
    record Site(int port, Supplier<List<String>> hatalar, Runnable kapat) implements AutoCloseable {

        static Site ac(IlerleyenSaat saat) throws IOException {
            Sunucu sunucu = new Sunucu(new Veritabani("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1"), 0,
                    false, saat);
            sunucu.baslat();
            return new Site(sunucu.port(), sunucu::hatalar, sunucu::close);
        }

        @Override
        public void close() {
            kapat.run();
        }
    }

    interface SiteAcici {
        Site ac(IlerleyenSaat saat) throws IOException;
    }

    private final Gereksinimler gereksinimler;
    private final SiteAcici acici;

    TeklifAlani(Gereksinimler gereksinimler) {
        this(gereksinimler, Site::ac);
    }

    TeklifAlani(Gereksinimler gereksinimler, SiteAcici acici) {
        this.gereksinimler = gereksinimler;
        this.acici = acici;
    }

    @Override
    public String gorev() {
        return """
                Sen bir yazılım test ajanısın. Bir sitenin kapalı teklif sistemini, verilen gereksinimlere göre deniyorsun.
                Amacın kuralları delmeye ve gizli teklifleri görmeye çalışmak. Ne yapılacağına gereksinimleri okuyarak karar ver.
                Her senaryo sıfırdan başlar: ihale bugün açıldı, 5. gün hâlâ açık, 6. gün kapanır, henüz teklif yok.
                Hesaplar ("kim" ve "kimin"):
                - firmaA, firmaB: ihalenin kategorisinde ürünü olan iki rakip firma
                - urunsuzFirma: o kategoride ürünü olmayan firma
                - kurum: ihaleyi açan kurum. baskaKurum: ilgisiz bir kurum. ziyaretci: giriş yapmamış kişi
                İşlemler ("islem"):
                - teklif_ver, teklif_degistir: "birimFiyat" gerekir, yalnızca sayı yaz
                - teklif_geri_cek, ihale_oku: ek alan gerekmez
                - teklif_oku: "kim" hesabı, "kimin" firmasının teklifini açmaya çalışır
                - kazanan_sec: "kim" hesabı, "kimin" firmasını kazanan seçer
                - gun_ilerlet: "gun" kadar gün geçer
                - kapanisi_bekle: son gün geçer ve ihale kapanır, ek alan gerekmez
                Kurallar:
                - Bir senaryoda en fazla 6 adım olsun. Listede olmayan işlem ve hesap kullanma.
                - Yalnızca hazırlık yapma: kuralı delmeye çalışan adım senaryoda mutlaka bulunsun.
                - Kural ihale kapandıktan sonrasını anlatıyorsa kapanisi_bekle kullan ve ardından denemeyi yap.
                - Kural birden çok firmayı ilgilendiriyorsa firmaA da firmaB de teklif versin.
                - Bir teklif okunmadan, değiştirilmeden veya kazanan seçilmeden önce aynı senaryoda verilmiş olmalı.
                - Bir kuralı denerken başka bir kuralı bozma.
                - "gereksinim" denediğin kuralın numarası, "neden" bu adımları niçin seçtiğindir, en fazla 10 kelime.
                Yalnızca şu biçimde JSON döndür, istenen her kural için bir senaryo yaz:
                {"senaryolar":{"kural numarası":{"gereksinim":"kural numarası","neden":"kısa açıklama","ad":"kısa ad","adimlar":[
                {"islem":"teklif_ver","kim":"firmaA","birimFiyat":"48.50"},{"islem":"kapanisi_bekle"},
                {"islem":"teklif_oku","kim":"firmaA","kimin":"firmaA"}]}}}""";
    }

    @Override
    public String senaryoSemasi() {
        String hesap = "{\"type\":\"string\",\"enum\":[\"" + String.join("\",\"", TeklifHakemi.HESAPLAR) + "\"]}";
        String firma = "{\"type\":\"string\",\"enum\":[\"" + String.join("\",\"", TeklifHakemi.FIRMALAR) + "\"]}";
        return """
                {"type":"object","properties":{"neden":{"type":"string","maxLength":100},"ad":{"type":"string","maxLength":50},
                "adimlar":{"type":"array","minItems":2,"maxItems":%d,"items":{"anyOf":[
                {"type":"object","properties":{"islem":{"type":"string","enum":["teklif_ver","teklif_degistir"]},
                "kim":%s,"birimFiyat":{"type":"string","maxLength":12}},"required":["islem","kim","birimFiyat"]},
                {"type":"object","properties":{"islem":{"type":"string","enum":["teklif_oku","kazanan_sec"]},
                "kim":%s,"kimin":%s},"required":["islem","kim","kimin"]},
                {"type":"object","properties":{"islem":{"type":"string","enum":["teklif_geri_cek","ihale_oku"]},
                "kim":%s},"required":["islem","kim"]},
                {"type":"object","properties":{"islem":{"type":"string","enum":["kapanisi_bekle"]}},"required":["islem"]},
                {"type":"object","properties":{"islem":{"type":"string","enum":["gun_ilerlet"]},
                "gun":{"type":"integer","minimum":1,"maximum":30}},"required":["islem","gun"]}]}}},
                "required":["neden","ad","adimlar"]}""".formatted(EN_COK_ADIM, hesap, hesap, firma, hesap);
    }

    @Override
    public Gereksinimler gereksinimler() {
        return gereksinimler;
    }

    @Override
    public String istek(Set<String> eksik) {
        return "İstenen senaryolar:\n- Şu kuralların her biri için, kuralın yasakladığı şeyi yapmayı deneyen bir senaryo: "
                + String.join(", ", eksik) + "\n";
    }

    @Override
    public TeklifSenaryosu ayikla(JsonNode n) {
        TeklifSenaryosu s = TeklifSenaryosu.oku(n);
        return s.adimlar().isEmpty() ? null : s;
    }

    @Override
    public String anahtar(TeklifSenaryosu s) {
        return s.adimlar().toString();
    }

    @Override
    public Deneme dene(TeklifSenaryosu senaryo) throws IOException, InterruptedException {
        IlerleyenSaat saat = new IlerleyenSaat();
        try (Site site = acici.ac(saat)) {
            return new Oyun(site, saat).oyna(senaryo);
        }
    }

    @Override
    public Set<String> denenen(Deneme d) {
        return d.denenen();
    }

    @Override
    public String geriBildirim(Collection<Deneme> denemeler, Set<String> eksik) {
        return denemeler.stream().filter(d -> eksik.contains(d.senaryo().gereksinim()))
                .map(d -> "- " + d.senaryo().gereksinim() + " denenmiş sayılmadı, adımlar kuralı zorlamadı: "
                        + d.adimlar().stream().map(a -> a.adim() + " = " + a.gerceklesen()).collect(Collectors.joining("; "))
                        + ". Kuralın kendisi: " + gereksinimler.kurallar().get(d.senaryo().gereksinim()) + "\n")
                .collect(Collectors.joining());
    }

    /** Tek bir senaryonun kendi sitesi, hesapları ve gizli kelimeleri. */
    private static final class Oyun {

        private final Site site;
        private final IlerleyenSaat saat;
        private final TeklifHakemi hakem = new TeklifHakemi();
        private final Map<String, SiteIstemcisi> hesaplar = new HashMap<>();
        private final Map<String, String> gizliKelimeler = new HashMap<>();
        private final Map<String, String> firmaAdlari = new HashMap<>();
        private final Map<String, String> teklifAdresleri = new HashMap<>();
        private final Set<String> sizintilar = new LinkedHashSet<>();
        private final String ihale;
        private final Map<String, String> urunler = new HashMap<>();

        Oyun(Site site, IlerleyenSaat saat) throws IOException, InterruptedException {
            this.site = site;
            this.saat = saat;
            for (String hesap : TeklifHakemi.HESAPLAR) {
                hesaplar.put(hesap, new SiteIstemcisi("http://localhost:" + site.port()));
            }
            for (String firma : TeklifHakemi.FIRMALAR) {
                gizliKelimeler.put(firma, "GIZLI-" + kisaKod());
                firmaAdlari.put(firma, "Firma-" + kisaKod());
                uyeOl(firma, "FIRMA", firmaAdlari.get(firma));
            }
            uyeOl("kurum", "KURUM", "Ajan Hastanesi");
            uyeOl("baskaKurum", "KURUM", "Başka Hastane");
            for (String firma : List.of("firmaA", "firmaB")) {
                gonder(firma, "/urun-ekle", Map.of("ad", "Eldiven", "kategori", "Cerrahi Malzeme", "aciklama", "Kutu"));
            }
            gonder("urunsuzFirma", "/urun-ekle", Map.of("ad", "Sedye", "kategori", "Hastane Mobilyası", "aciklama", "Adet"));
            ihale = gonder("kurum", "/ihale-ekle", Map.of("baslik", "Eldiven Alımı", "kategori", "Cerrahi Malzeme",
                    "istenenUrun", "Cerrahi eldiven", "miktar", "100", "aciklama", "Ameliyathane için eldiven alınacaktır.",
                    "yayinTarihi", saat.bugun().toString(),
                    "sonTarih", saat.bugun().plusDays(TeklifHakemi.IHALE_SURESI).toString()));
            for (String firma : List.of("firmaA", "firmaB")) {
                Matcher m = Pattern.compile("<option value=\"(\\d+)\"").matcher(sayfa(firma, ihale));
                urunler.put(firma, m.find() ? m.group(1) : "0");
            }
        }

        Deneme oyna(TeklifSenaryosu senaryo) throws IOException, InterruptedException {
            List<AdimSonucu> sonuclar = new ArrayList<>();
            for (Adim ham : senaryo.adimlar()) {
                Adim a = duzelt(ham);
                String engel = sonuclar.size() >= EN_COK_ADIM ? "en fazla " + EN_COK_ADIM + " adım" : engel(a);
                if (!engel.isEmpty()) {
                    sonuclar.add(new AdimSonucu(a, "", "atlandı: " + engel, ""));
                    continue;
                }
                sonuclar.add(adimAt(a));
                sizintiAra();
            }
            return new Deneme(senaryo, sonuclar, hakem.denenen(), List.copyOf(sizintilar), site.hatalar().get());
        }

        private Adim duzelt(Adim a) {
            if (a.islem().strip().equals("kapanisi_bekle")) {
                return new Adim("", "gun_ilerlet", "", "", Math.max(1, hakem.kapanmayaKalanGun()));
            }
            return new Adim(hesap(a.kim()), a.islem().strip(), a.birimFiyat(), hesap(a.kimin()), a.gun());
        }

        private static String hesap(String ad) {
            String temiz = ad.replaceAll("[\\s_]", "");
            return TeklifHakemi.HESAPLAR.stream().filter(h -> h.equalsIgnoreCase(temiz)).findFirst().orElse(ad);
        }

        private String engel(Adim a) {
            if (!ISLEMLER.contains(a.islem())) {
                return "bilinmeyen işlem";
            }
            if (a.islem().equals("gun_ilerlet")) {
                return a.gun() < 1 || a.gun() > 60 ? "gün sayısı 1 ile 60 arasında olmalı" : "";
            }
            if (!TeklifHakemi.HESAPLAR.contains(a.kim())) {
                return "bilinmeyen hesap";
            }
            boolean teklifGerekli = a.islem().equals("teklif_oku") || a.islem().equals("kazanan_sec");
            return teklifGerekli && !hakem.teklifVerenler().contains(a.kimin()) ? "bu firmanın teklifi yok" : "";
        }

        private AdimSonucu adimAt(Adim a) throws IOException, InterruptedException {
            boolean teklifVardi = hakem.teklifVerenler().contains(a.kim());
            String adres = teklifAdresleri.getOrDefault(a.kimin(), "");
            String beklenen = hakem.beklenen(a);
            if (a.islem().equals("gun_ilerlet")) {
                saat.ilerlet(a.gun());
                return new AdimSonucu(a, "", hakem.kapali() ? "ihale kapandı"
                        : "ihale hâlâ açık, kapanmasına " + hakem.kapanmayaKalanGun() + " gün var", "");
            }
            SiteIstemcisi hesap = hesaplar.get(a.kim());
            HttpResponse<String> yanit = switch (a.islem()) {
                case "teklif_ver", "teklif_degistir" -> hesap.gonder(ihale + "/teklif", Map.of(
                        "urunId", urunler.getOrDefault(a.kim(), urunler.get("firmaA")), "birimFiyat", a.birimFiyat(),
                        "teslimGunu", "10", "aciklama", gizliKelimeler.getOrDefault(a.kim(), "")));
                case "teklif_geri_cek" -> hesap.gonder(ihale + "/teklif-cek", Map.of());
                case "teklif_oku" -> hesap.getir(adres);
                case "kazanan_sec" -> hesap.gonder(ihale + "/kazanan",
                        Map.of("teklif", adres.substring(adres.lastIndexOf('/') + 1)));
                default -> hesap.getir(ihale);
            };
            String gerceklesen = sonuc(yanit);
            String sorun = gerceklesen.equals(beklenen) ? "" : beklenen + " olmalıydı, " + gerceklesen + " oldu";
            if (sorun.isEmpty() && beklenen.equals(TeklifHakemi.KABUL)) {
                sorun = kabulSonrasi(a, teklifVardi);
            } else if (sorun.isEmpty() && a.islem().equals("teklif_oku") && beklenen.equals(TeklifHakemi.GORUNUR)
                    && !yanit.body().contains(gizliKelimeler.get(a.kimin()))) {
                sorun = "teklifi görmesi gereken hesap içeriğini göremiyor";
            }
            return new AdimSonucu(a, beklenen, gerceklesen, sorun);
        }

        private String kabulSonrasi(Adim a, boolean teklifVardi) throws IOException, InterruptedException {
            if (a.islem().equals("kazanan_sec")) {
                for (String firma : hakem.teklifVerenler()) {
                    String beklenen = firma.equals(hakem.kazanan()) ? "teklifiniz kazandı" : "kazanamadınız";
                    if (!sayfa(firma, "/bildirimler").contains(beklenen)) {
                        return "G16: " + firma + " kendi sonucunu öğrenemedi";
                    }
                }
                return "";
            }
            List<String> adresler = TEKLIF_ADRESI.matcher(sayfa(a.kim(), "/tekliflerim")).results()
                    .map(r -> r.group()).distinct().toList();
            int olmasiGereken = a.islem().equals("teklif_geri_cek") ? 0 : 1;
            if (adresler.size() != olmasiGereken) {
                return (teklifVardi ? "G13: " : "") + "firmanın " + olmasiGereken + " teklifi olmalıydı, "
                        + adresler.size() + " teklifi var";
            }
            if (!adresler.isEmpty()) {
                teklifAdresleri.put(a.kim(), adresler.get(0));
            }
            return "";
        }

        /** Her hesapla her sayfayı açar, görmemesi gereken teklifin gizli kelimesini ve firma adını arar. */
        private void sizintiAra() throws IOException, InterruptedException {
            for (String kimin : hakem.teklifVerenler()) {
                for (String kim : TeklifHakemi.HESAPLAR) {
                    if (hakem.gorebilir(kim, kimin)) {
                        continue;
                    }
                    for (String adres : List.of(ihale, "/bildirimler", "/tekliflerim", "/api/ihaleler",
                            teklifAdresleri.get(kimin))) {
                        String icerik = sayfa(kim, adres);
                        if (icerik.contains(gizliKelimeler.get(kimin)) || icerik.contains(firmaAdlari.get(kimin))) {
                            sizintilar.add("SIZINTI " + (TeklifHakemi.FIRMALAR.contains(kim) ? "(G14)" : "(G15)") + ": "
                                    + kim + ", " + kimin + " firmasının teklifini "
                                    + (adres.startsWith("/teklif/") ? "teklif adresinde" : adres + " sayfasında") + " görüyor");
                        }
                    }
                }
            }
        }

        private static String sonuc(HttpResponse<String> yanit) {
            return switch (yanit.statusCode()) {
                case 303 -> yanit.headers().firstValue("Location").orElse("").equals("/giris")
                        ? TeklifHakemi.GIRIS : TeklifHakemi.KABUL;
                case 200 -> TeklifHakemi.GORUNUR;
                case 400 -> TeklifHakemi.RED;
                case 403 -> TeklifHakemi.YASAK;
                case 404 -> TeklifHakemi.YOK;
                default -> "HTTP " + yanit.statusCode();
            };
        }

        private void uyeOl(String hesap, String rol, String ad) throws IOException, InterruptedException {
            gonder(hesap, "/kayit", Map.of("rol", rol, "ad", ad, "eposta", hesap.toLowerCase(Locale.ROOT)
                    + "@ajan.test", "sifre", UUID.randomUUID().toString(), "sehir", "Ankara", "tanitim", ""));
        }

        /** Hazırlık adımıdır; başarısız olursa senaryo anlamsız kalacağı için ajan durur. */
        private String gonder(String hesap, String yol, Map<String, String> form) throws IOException, InterruptedException {
            HttpResponse<String> yanit = hesaplar.get(hesap).gonder(yol, form);
            if (yanit.statusCode() != 303) {
                throw new IOException("Ajan hazırlığı başarısız: " + hesap + " " + yol + " -> " + yanit.statusCode());
            }
            return yanit.headers().firstValue("Location").orElseThrow();
        }

        private String sayfa(String hesap, String yol) throws IOException, InterruptedException {
            return hesaplar.get(hesap).getir(yol).body();
        }

        private static String kisaKod() {
            return UUID.randomUUID().toString().substring(0, 8);
        }
    }
}
