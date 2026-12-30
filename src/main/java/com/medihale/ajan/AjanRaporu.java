package com.medihale.ajan;

import com.medihale.ajan.KesifDongusu.Kesif;
import com.medihale.ajan.KesifDongusu.Tur;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Rapordaki bütün sayıları ve sonuçları kod yazar. Modelin yazdığı iki bölüm ayrıca belirtilir. */
final class AjanRaporu {

    private final String model;
    private final Gereksinimler ihaleKurallari;
    private final Kesif<IhaleAlani.Deneme> ihale;
    private final Gereksinimler teklifKurallari;
    private final Kesif<TeklifAlani.Deneme> teklif;

    AjanRaporu(String model, Gereksinimler ihaleKurallari, Kesif<IhaleAlani.Deneme> ihale,
               Gereksinimler teklifKurallari, Kesif<TeklifAlani.Deneme> teklif) {
        this.model = model;
        this.ihaleKurallari = ihaleKurallari;
        this.ihale = ihale;
        this.teklifKurallari = teklifKurallari;
        this.teklif = teklif;
    }

    boolean hataVar() {
        return hatali(ihale, AjanRaporu::ihaleHatali) + hatali(teklif, AjanRaporu::teklifHatali) > 0;
    }

    boolean basarili() {
        return !hataVar() && yeterli();
    }

    private boolean yeterli() {
        return ihaleKurallari.numaralar().size() - ihale.eksik().size() >= TestAjani.EN_AZ_IHALE_KURALI
                && teklifKurallari.numaralar().size() - teklif.eksik().size() >= TestAjani.EN_AZ_TEKLIF_KURALI;
    }

    /** Modele, nedeni yorumlaması için verilen ham bilgi. */
    String hataDokumu() {
        StringBuilder d = new StringBuilder();
        for (IhaleAlani.Deneme x : ihale.denemeler()) {
            if (ihaleHatali(x)) {
                d.append("- İhale formu. Gönderilen: ").append(x.senaryo().form()).append(". Sorun: ").append(x.sorun())
                        .append(". HTTP kodu: ").append(x.httpKodu()).append(". Sayfadaki mesaj: ")
                        .append(bosVeya(x.sayfadakiMesaj(), "yok")).append(". Sunucu logu: ")
                        .append(bosVeya(String.join("; ", x.sunucuHatalari()), "kayıt yok")).append('\n');
            }
        }
        for (TeklifAlani.Deneme x : teklif.denemeler()) {
            if (teklifHatali(x)) {
                d.append("- Kapalı teklif. Adımlar: ").append(adimlar(x)).append(". Sorunlar: ")
                        .append(String.join("; ", x.sorunlar())).append('\n');
            }
        }
        for (String kural : ihaleKurallari.numaralar()) {
            d.append(d.indexOf(kural) >= 0 ? kural + ": " + ihaleKurallari.kurallar().get(kural) + "\n" : "");
        }
        for (String kural : teklifKurallari.numaralar()) {
            d.append(d.indexOf(kural) >= 0 ? kural + ": " + teklifKurallari.kurallar().get(kural) + "\n" : "");
        }
        return d.toString();
    }

    String yaz(String neden, String oneri) {
        StringBuilder r = new StringBuilder("# AI Agent test raporu\n\n**Sonuç: ")
                .append(basarili() ? "BAŞARILI" : "BAŞARISIZ").append("**\n\nModel: ").append(model).append("\n\n");
        if (!yeterli()) {
            r.append("**Ajan yeterli kuralı deneyemedi.** En az ").append(TestAjani.EN_AZ_IHALE_KURALI)
                    .append(" ihale ve ").append(TestAjani.EN_AZ_TEKLIF_KURALI).append(" teklif kuralı denenmeli.\n\n");
        }
        r.append("| Bölüm | Senaryo | Tur | Denenen kural | Hatalı senaryo |\n|---|---|---|---|---|\n");
        ozet(r, "İhale formu", ihaleKurallari, ihale, hatali(ihale, AjanRaporu::ihaleHatali));
        ozet(r, "Teklif gizliliği", teklifKurallari, teklif, hatali(teklif, AjanRaporu::teklifHatali));
        hatalar(r);
        if (!neden.isEmpty()) {
            r.append("\n## Olası neden\n\nBu bölümü model, yukarıdaki hatalara ve loglara bakarak yazdı.\n\n")
                    .append(neden).append('\n');
        }
        ihaleBolumu(r);
        teklifBolumu(r);
        return r.append("\n## Modelin test önerileri\n\nBu bölümü model yazdı, uygulamadan önce kontrol edilmelidir.\n\n")
                .append(oneri).append('\n').toString();
    }

    private void hatalar(StringBuilder r) {
        if (!hataVar()) {
            return;
        }
        r.append("\n## Bulunan hatalar\n\n");
        for (IhaleAlani.Deneme d : ihale.denemeler()) {
            if (ihaleHatali(d)) {
                Senaryo s = d.senaryo();
                r.append("- **").append(hucre(s.ad())).append(":** ").append(d.sorun()).append(". Site ")
                        .append(d.gerceklesen()).append(" yanıtı verdi (HTTP ").append(d.httpKodu()).append("). Tarihler: ")
                        .append(hucre(s.yayinTarihi() + " / " + s.sonTarih())).append(", başlık: ").append(hucre(s.baslik()))
                        .append(d.sayfadakiMesaj().isEmpty() ? "" : ", sayfadaki mesaj: " + hucre(d.sayfadakiMesaj()))
                        .append(d.sunucuHatalari().isEmpty() ? "" : ", sunucu logu: "
                                + hucre(String.join("; ", d.sunucuHatalari()))).append(".\n");
            }
        }
        for (TeklifAlani.Deneme d : teklif.denemeler()) {
            if (teklifHatali(d)) {
                r.append("- **").append(hucre(d.senaryo().ad())).append(":** ")
                        .append(String.join("; ", d.sorunlar())).append(".\n");
            }
        }
    }

    private void ihaleBolumu(StringBuilder r) {
        r.append("\n## İhale formu\n");
        kapsam(r, ihaleKurallari, ihale, d -> KuralHakemi.denenen(d.senaryo()), AjanRaporu::ihaleHatali);
        long dogru = ihale.denemeler().stream().filter(IhaleAlani.Deneme::modelDogruTahminEtti).count();
        r.append("\n### Senaryolar\n\nModel, ").append(ihale.denemeler().size()).append(" senaryonun ").append(dogru)
                .append(" tanesinde sonucu doğru tahmin etti. Karar bu tahmine göre değil, kurallara göre verildi.\n\n")
                .append("| Senaryo | Modelin hedefi | Başlık | Kategori | Ürün ve miktar | Tarihler | Bozduğu kural | Olması gereken | Site |"
                        + " Model |\n|---|---|---|---|---|---|---|---|---|---|\n");
        for (IhaleAlani.Deneme d : ihale.denemeler()) {
            Senaryo s = d.senaryo();
            satir(r, s.ad(), s.gereksinim(), s.baslik(), s.kategori(), s.istenenUrun() + ", " + s.miktar(),
                    s.yayinTarihi() + " / " + s.sonTarih(), bosVeya(String.join(", ", d.ihlaller()), "-"), d.beklenen(),
                    d.gerceklesen() + (ihaleHatali(d) ? " (HATA)" : ""), s.modelBeklentisi());
        }
    }

    private void teklifBolumu(StringBuilder r) {
        r.append("\n## Teklif gizliliği\n\nAjan iki rakip firma, ürünsüz firma, iki kurum ve ziyaretçi hesabıyla davrandı. "
                + "Her adımdan sonra bütün hesaplarla ihale, bildirim, teklif sayfaları ve API açılıp gizli kelime arandı.\n");
        kapsam(r, teklifKurallari, teklif, TeklifAlani.Deneme::denenen, AjanRaporu::teklifHatali);
        r.append("\n### Senaryolar\n\n| Senaryo | Modelin hedefi | Adımlar ve sitenin yanıtı | Denenen kural | Sonuç |\n|---|---|---|---|---|\n");
        for (TeklifAlani.Deneme d : teklif.denemeler()) {
            r.append("| ").append(hucre(d.senaryo().ad())).append(" | ").append(hucre(d.senaryo().gereksinim()))
                    .append(" | ").append(kacis(adimlar(d))).append(" | ")
                    .append(bosVeya(String.join(", ", d.denenen()), "-")).append(" | ")
                    .append(teklifHatali(d) ? "HATA" : "Geçti").append(" |\n");
        }
        List<String> atlanan = teklif.denemeler().stream().flatMap(d -> d.adimlar().stream())
                .filter(TeklifAlani.AdimSonucu::atlandi).map(a -> a.adim() + " (" + a.gerceklesen() + ")").distinct().toList();
        if (!atlanan.isEmpty()) {
            r.append("\nModelin yazdığı ama çalıştırılmayan adımlar: ").append(kacis(String.join("; ", atlanan))).append(".\n");
        }
    }

    private static <D> void ozet(StringBuilder r, String ad, Gereksinimler g, Kesif<D> k, long hatali) {
        int hepsi = g.numaralar().size();
        satir(r, ad, String.valueOf(k.denemeler().size()), String.valueOf(k.turlar().size()),
                hepsi - k.eksik().size() + " / " + hepsi, String.valueOf(hatali));
    }

    private static <D> void kapsam(StringBuilder r, Gereksinimler g, Kesif<D> k,
                                   Function<D, Set<String>> denenen, Function<D, Boolean> hataliMi) {
        r.append("\n### Kural kapsamı\n\n| Kural | Gereksinim | Senaryo | Sonuç |\n|---|---|---|---|\n");
        g.kurallar().forEach((no, metin) -> {
            List<D> ilgili = k.denemeler().stream().filter(d -> denenen.apply(d).contains(no)).toList();
            satir(r, no, metin, String.valueOf(ilgili.size()), ilgili.isEmpty() ? "Denenemedi"
                    : ilgili.stream().anyMatch(hataliMi::apply) ? "HATA" : "Geçti");
        });
        if (!k.eksik().isEmpty()) {
            r.append("\n**Uyarı:** Ajan ").append(k.turlar().size()).append(" turda şu kuralları deneyemedi: ")
                    .append(String.join(", ", k.eksik())).append(".\n\n").append(k.eksikNotu().replace("<", "&lt;"));
        }
        r.append("\n### Turlar\n\n| Tur | Modelden istenen kurallar | Çalışan senaryo | İlk kez denenen kurallar |\n|---|---|---|---|\n");
        for (Tur t : k.turlar()) {
            satir(r, String.valueOf(t.no()), String.join(", ", t.istenen()), String.valueOf(t.senaryo()),
                    bosVeya(String.join(", ", t.eklenen()), "-"));
        }
    }

    private static String adimlar(TeklifAlani.Deneme d) {
        return d.adimlar().stream().map(a -> a.adim() + " → " + a.gerceklesen()).collect(Collectors.joining("; "));
    }

    private static <D> long hatali(Kesif<D> k, Function<D, Boolean> hataliMi) {
        return k.denemeler().stream().filter(hataliMi::apply).count();
    }

    private static boolean ihaleHatali(IhaleAlani.Deneme d) {
        return !d.sorun().isEmpty();
    }

    private static boolean teklifHatali(TeklifAlani.Deneme d) {
        return !d.sorunlar().isEmpty();
    }

    private static void satir(StringBuilder r, String... hucreler) {
        r.append("| ");
        for (String h : hucreler) {
            r.append(hucre(h)).append(" | ");
        }
        r.setLength(r.length() - 1);
        r.append('\n');
    }

    private static String hucre(String metin) {
        String tek = kacis(metin);
        return tek.length() > 90 ? tek.substring(0, 90) + "..." : tek;
    }

    private static String kacis(String metin) {
        return metin.replaceAll("\\s+", " ").replace("|", "\\|").replace("<", "&lt;");
    }

    private static String bosVeya(String metin, String yoksa) {
        return metin.isEmpty() ? yoksa : metin;
    }
}
