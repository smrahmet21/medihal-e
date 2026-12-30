package com.medihale;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public final class Sayfa {

    private static final Locale TURKCE = Locale.forLanguageTag("tr");
    private static final DateTimeFormatter TARIH = DateTimeFormatter.ofPattern("d MMMM yyyy", TURKCE);

    private Sayfa() {
    }

    public static String kacis(String metin) {
        return metin == null ? "" : metin.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    static String ziyaretciMenusu() {
        return "<a href=\"/giris\">Giriş yap</a><a class=\"dugme\" href=\"/kayit\">Üye ol</a>";
    }

    static String menu(Kullanici k, int okunmamis) {
        String ozel = k.rol() == Rol.KURUM
                ? "<a class=\"dugme\" href=\"/ihale-ekle\">İhale ekle</a>"
                : "<a href=\"/bildirimler\" id=\"bildirim\">Bildirimler"
                + (okunmamis > 0 ? " <b class=\"sayi\">" + okunmamis + "</b>" : "")
                + "</a><a href=\"/tekliflerim\" id=\"tekliflerim\">Tekliflerim</a><a href=\"/firma/" + k.id() + "\">Sayfam</a><a class=\"dugme\" href=\"/urun-ekle\">Ürün ekle</a>";
        return ozel + "<form method=\"post\" action=\"/cikis\"><button class=\"duz\" id=\"cikis\">Çıkış</button></form>";
    }

    private static String cerceve(String baslik, String menu, String govde) {
        return """
                <!DOCTYPE html>
                <html lang="tr"><head><meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1">
                <title>%s | MEDİHAL-E</title><link rel="stylesheet" href="/stil.css"></head><body>
                <header><div class="ic"><a class="logo" href="/">MEDİHAL-E</a>
                <nav><a href="/ihaleler">İhaleler</a><a href="/firmalar">Firmalar</a>%s</nav></div></header>
                %s
                <footer><div class="ic">MEDİHAL-E, Yazılım Doğrulama ve Geçerleme dersi projesidir. Örnek kayıtlar gerçek kurum ya da firmalara ait değildir.</div></footer>
                </body></html>""".formatted(kacis(baslik), menu, govde);
    }

    static String mesaj(String menu, String baslik, String metin) {
        return cerceve(baslik, menu, "<main class=\"ic dar\"><h1>" + kacis(baslik) + "</h1><p>" + kacis(metin)
                + "</p><p><a href=\"/\">Ana sayfaya dön</a></p></main>");
    }

    static String ana(String menu, List<Ihale> acik, List<Kullanici> firmalar, LocalDate bugun) {
        return cerceve("Medikal ihaleler", menu, """
                <section class="kapak"><div class="ic"><h1>Medikal ihaleler ve tedarikçiler aynı yerde</h1>
                <p>Kurumlar ihalelerini duyurur. Firmalar kendi alanındaki ihalelerden haberdar olur ve diğer firmaların göremediği kapalı teklifler verir.</p>
                <form action="/ihaleler" class="ara"><input name="q" id="ara" aria-label="İhale ara" placeholder="Eldiven, tansiyon aleti, kurum adı">
                <button id="ara-dugme">İhale ara</button></form></div></section>
                <main class="ic"><h2>Kategoriler</h2>%s<h2>Açık ihaleler</h2>%s<h2>Firmalar</h2>%s</main>
                """.formatted(kategoriKutulari(), ihaleListesi(acik, bugun), firmaListesi(firmalar)));
    }

    private static String kategoriKutulari() {
        return Ihale.KATEGORILER.stream().map(k -> "<li><a class=\"" + Gorsel.kisaAd(k) + "\" href=\"/ihaleler?kategori="
                + URLEncoder.encode(k, StandardCharsets.UTF_8) + "\">" + foto(Gorsel.kategori(k)) + "<span>" + k + "</span></a></li>")
                .collect(Collectors.joining("", "<ul class=\"kategoriler\">", "</ul>"));
    }

    /** Yanında aynı bilgi yazıyla da bulunduğu için alt metni boştur. */
    private static String foto(String adres) {
        return "<img src=\"" + adres + "\" alt=\"\" width=\"640\" height=\"480\">";
    }

    private static String kategoriEtiketi(String kategori) {
        return "<span class=\"etiket " + Gorsel.kisaAd(kategori) + "\">" + kacis(kategori) + "</span>";
    }

    static String ihaleler(String menu, Map<String, String> s, List<Ihale> liste, LocalDate bugun) {
        String durumlar = "<option value=\"\">Tüm durumlar</option>";
        for (IhaleDurumu d : IhaleDurumu.values()) {
            durumlar += secenek(d.name(), d.etiket, s.get("durum"));
        }
        return cerceve("İhaleler", menu, """
                <main class="ic"><h1>İhaleler</h1>
                <form class="suz"><input name="q" id="ara" aria-label="Ara" placeholder="Başlık, kurum veya açıklama" value="%s">
                <select name="kategori" aria-label="Kategori"><option value="">Tüm kategoriler</option>%s</select>
                <select name="durum" id="durum" aria-label="Durum">%s</select><button id="ara-dugme">Ara</button></form>
                <p class="not" id="sonuc">%d ihale bulundu</p>%s</main>
                """.formatted(kacis(s.get("q")), kategoriler(s.get("kategori")), durumlar, liste.size(),
                ihaleListesi(liste, bugun)));
    }

    static String ihale(String menu, Ihale i, LocalDate bugun, String teklifBolumu) {
        String sartlar = i.sartlar().isEmpty() ? ""
                : "<h2>Teknik şartlar</h2><p class=\"metin\">" + kacis(i.sartlar()) + "</p>";
        return cerceve(i.baslik(), menu, """
                <main class="ic dar"><div class="ust-foto">%s</div><p class="etiketler">%s%s</p><h1 id="baslik">%s</h1><p class="not">%s</p><p class="metin">%s</p>
                <dl class="kutu"><div><dt>İstenen ürün</dt><dd id="istek">%s</dd></div><div><dt>Miktar</dt><dd>%s</dd></div>
                <div><dt>Yayın tarihi</dt><dd>%s</dd></div><div><dt>Son tarih</dt><dd>%s</dd></div></dl>
                %s%s<p class="ara-bosluk"><a href="/ihaleler">Tüm ihaleler</a></p></main>
                """.formatted(foto(Gorsel.urun(i.kategori(), i.istenenUrun())), durum(i, bugun),
                kategoriEtiketi(i.kategori()), kacis(i.baslik()), kacis(i.kurum()), kacis(i.aciklama()), kacis(i.istenenUrun()), miktar(i), i.yayinTarihi().format(TARIH),
                i.sonTarih().format(TARIH), sartlar, teklifBolumu));
    }

    static String ziyaretciTeklifi(Ihale i, LocalDate bugun) {
        return i.durum(bugun) == IhaleDurumu.KAPALI ? ""
                : "<p class=\"bos\">Teklif vermek için firma hesabınızla <a href=\"/giris\">giriş yapın</a>.</p>";
    }

    static String firmaTeklifi(Ihale i, List<Urun> urunler, Optional<Teklif> teklif, Optional<TeklifAraligi> aralik,
                               LocalDate bugun, Map<String, String> f, String hata) {
        IhaleDurumu durum = i.durum(bugun);
        String ozet = teklif.map(t -> teklifOzeti(t, i)).orElse("");
        String icerik;
        if (durum == IhaleDurumu.YAKINDA) {
            icerik = "<p class=\"bos\">Teklif verme " + i.yayinTarihi().format(TARIH) + " günü başlıyor.</p>"
                    + (urunler.isEmpty() ? "" : aralikKutusu(i, aralik));
        } else if (durum == IhaleDurumu.KAPALI) {
            icerik = teklif.isEmpty() ? "<p class=\"bos\">Bu ihale kapandı, teklif vermediniz.</p>" : ozet;
        } else if (urunler.isEmpty()) {
            icerik = "<p class=\"bos\" id=\"urun-yok\">Teklif vermek için " + kacis(i.kategori())
                    + " alanında ürününüz olmalı. <a href=\"/urun-ekle\">Ürün ekleyin</a>.</p>";
        } else {
            icerik = ozet + aralikUyarisi(teklif, aralik) + aralikKutusu(i, aralik) + teklifFormu(i, urunler, teklif, f);
        }
        return "<section id=\"teklif\"><h2>Teklifiniz</h2>" + hataKutusu(hata) + icerik + "</section>";
    }

    private static String aralikKutusu(Ihale i, Optional<TeklifAraligi> aralik) {
        return "<div class=\"aralik\" id=\"aralik\"><h3>Önerilen teklif aralığı</h3>" + aralik.map(a -> "<dl>"
                + aralikDegeri("Alt sınır", a.alt(), i) + aralikDegeri("Orta değer", a.orta(), i)
                + aralikDegeri("Üst sınır", a.ust(), i) + "</dl><p class=\"not\">" + kacis(i.istenenUrun())
                + " için son 12 ayda kapanan ihalelerdeki " + a.teklifSayisi()
                + " teklife göre hesaplandı. Bu bir öneridir, farklı bir fiyat verebilirsiniz.</p>")
                .orElse("<p>Bu ürün için yeterli geçmiş veri yok.</p>") + "</div>";
    }

    private static String aralikDegeri(String ad, BigDecimal birimFiyat, Ihale i) {
        return "<div><dt>" + ad + "</dt><dd>" + para(birimFiyat.multiply(BigDecimal.valueOf(i.miktar())))
                + "</dd><p class=\"not\">" + para(birimFiyat) + " / " + kacis(i.birim()) + "</p></div>";
    }

    private static String aralikUyarisi(Optional<Teklif> teklif, Optional<TeklifAraligi> aralik) {
        if (teklif.isEmpty() || aralik.isEmpty()) {
            return "";
        }
        BigDecimal fiyat = teklif.get().birimFiyat();
        String yon = fiyat.compareTo(aralik.get().alt()) < 0 ? "altında"
                : fiyat.compareTo(aralik.get().ust()) > 0 ? "üstünde" : "";
        return yon.isEmpty() ? "" : "<p class=\"uyari\" id=\"aralik-uyarisi\">Teklifiniz kaydedildi, ancak fiyatınız "
                + "önerilen aralığın " + yon + ". İsterseniz değiştirebilirsiniz.</p>";
    }

    private static String teklifFormu(Ihale i, List<Urun> urunler, Optional<Teklif> teklif, Map<String, String> f) {
        Map<String, String> d = !f.isEmpty() || teklif.isEmpty() ? f : Map.of(
                "urunId", String.valueOf(teklif.get().urunId()), "birimFiyat", teklif.get().birimFiyat().toPlainString(),
                "teslimGunu", String.valueOf(teklif.get().teslimGunu()), "aciklama", teklif.get().aciklama());
        String secenekler = urunler.stream()
                .map(u -> secenek(String.valueOf(u.id()), kacis(u.ad()), d.get("urunId"))).collect(Collectors.joining());
        String adres = "/ihale/" + i.id();
        return "<p class=\"not\">Teklifinizi diğer firmalar hiçbir zaman, kurum ise " + i.sonTarih().format(TARIH)
                + " günü bitene kadar göremez. O güne kadar değiştirebilirsiniz.</p>"
                + "<form class=\"form\" method=\"post\" action=\"" + adres + "/teklif\">"
                + "<div><label for=\"urunId\">Teklif ettiğiniz ürün</label><select id=\"urunId\" name=\"urunId\" required>"
                + secenekler + "</select></div><div class=\"iki\">"
                + alan("birimFiyat", "Birim fiyat (TL / " + kacis(i.birim()) + ")", "number", d,
                "required min=\"0.01\" max=\"10000000\" step=\"0.01\"")
                + alan("teslimGunu", "Teslim süresi (gün)", "number", d, "required min=\"1\" max=\"365\"") + "</div>"
                + metinAlani("aciklama", "Açıklama (isteğe bağlı)", d, "maxlength=\"1000\"")
                + "<button id=\"teklif-gonder\">" + (teklif.isEmpty() ? "Teklif ver" : "Teklifi değiştir") + "</button></form>"
                + (teklif.isEmpty() ? "" : "<form method=\"post\" action=\"" + adres
                + "/teklif-cek\"><button class=\"ikincil\" id=\"teklif-cek\">Teklifi geri çek</button></form>");
    }

    private static String teklifOzeti(Teklif t, Ihale i) {
        return "<dl id=\"teklif-ozeti\"><div><dt>Birim fiyat</dt><dd>" + para(t.birimFiyat()) + "</dd></div><div><dt>Toplam</dt><dd>"
                + para(t.toplam(i.miktar())) + "</dd></div><div><dt>Teslim</dt><dd>" + t.teslimGunu()
                + " gün</dd></div><div><dt>Sonuç</dt><dd id=\"teklif-sonucu\">" + t.sonuc().etiket + "</dd></div></dl>";
    }

    static String kurumTeklifleri(Ihale i, int sayi, List<Teklif> teklifler, LocalDate bugun, String hata) {
        String icerik;
        if (i.durum(bugun) != IhaleDurumu.KAPALI) {
            icerik = "<p class=\"bos\" id=\"teklif-sayisi\">" + sayi + " teklif verildi. Teklifler "
                    + i.sonTarih().format(TARIH) + " günü bittikten sonra görünür.</p>";
        } else if (teklifler.isEmpty()) {
            icerik = "<p class=\"bos\">Bu ihaleye teklif verilmedi.</p>";
        } else {
            boolean secildi = teklifler.stream().anyMatch(t -> t.sonuc() == TeklifSonucu.KAZANDI);
            icerik = (secildi ? "" : "<p class=\"not\">Kazananı bir kez seçebilirsiniz, seçim değiştirilemez.</p>")
                    + "<div class=\"kaydir\"><table id=\"teklifler\"><thead><tr><th>Firma</th><th>Ürün</th><th>Birim fiyat</th>"
                    + "<th>Toplam</th><th>Teslim</th><th>Sonuç</th></tr></thead><tbody>"
                    + teklifler.stream().map(t -> "<tr><td><a href=\"/teklif/" + t.id() + "\">" + kacis(t.firma())
                    + "</a></td><td>" + kacis(t.urun()) + "</td><td>" + para(t.birimFiyat()) + "</td><td>"
                    + para(t.toplam(i.miktar())) + "</td><td>" + t.teslimGunu() + " gün</td><td>"
                    + (secildi ? t.sonuc().etiket : "<form method=\"post\" action=\"/ihale/" + i.id()
                    + "/kazanan\"><button class=\"kucuk\" name=\"teklif\" value=\"" + t.id() + "\">Kazanan seç</button></form>")
                    + "</td></tr>").collect(Collectors.joining()) + "</tbody></table></div>";
        }
        return "<section id=\"teklif\"><h2>Gelen teklifler</h2>" + hataKutusu(hata) + icerik + "</section>";
    }

    static String teklif(String menu, Teklif t, Ihale i) {
        return cerceve("Teklif", menu, "<main class=\"ic dar\"><h1>" + kacis(i.baslik()) + "</h1><p class=\"not\">"
                + kacis(t.firma()) + ", " + kacis(t.urun()) + "</p>" + teklifOzeti(t, i) + "<p class=\"metin\">"
                + kacis(t.aciklama()) + "</p><p><a href=\"/ihale/" + i.id() + "\">İhaleye dön</a></p></main>");
    }

    static String tekliflerim(String menu, List<Teklif> liste, Map<Long, Ihale> ihaleler, LocalDate bugun) {
        String icerik = liste.isEmpty() ? "<p class=\"bos\">Henüz teklif vermediniz. <a href=\"/ihaleler?durum=ACIK\">Açık "
                + "ihalelere bakın</a>.</p>" : liste.stream().map(t -> {
                    Ihale i = ihaleler.get(t.ihaleId());
                    return "<li>" + foto(Gorsel.urun(i.kategori(), i.istenenUrun())) + "<div><h3><a href=\"/ihale/" + i.id() + "\">" + kacis(i.baslik()) + "</a></h3><p class=\"not\">"
                            + kacis(t.urun()) + ", " + para(t.birimFiyat()) + " / " + kacis(i.birim()) + ", toplam "
                            + para(t.toplam(i.miktar())) + "</p><p class=\"not\"><a href=\"/teklif/" + t.id()
                            + "\">Teklif ayrıntısı</a></p></div><div class=\"sag\">" + durum(i, bugun)
                            + "<p class=\"not\">" + t.sonuc().etiket + "</p></div></li>";
                }).collect(Collectors.joining("", "<ul class=\"satir\" id=\"teklif-listesi\">", "</ul>"));
        return cerceve("Tekliflerim", menu, "<main class=\"ic\"><h1>Tekliflerim</h1>" + icerik + "</main>");
    }

    static String firmalar(String menu, List<Kullanici> liste) {
        return cerceve("Firmalar", menu, "<main class=\"ic\"><h1>Firmalar</h1>" + firmaListesi(liste) + "</main>");
    }

    static String firma(String menu, Kullanici f, List<Urun> urunler) {
        String liste = urunler.isEmpty() ? "<p class=\"bos\">Bu firma henüz ürün eklemedi.</p>"
                : urunler.stream().map(u -> "<li>" + foto(Gorsel.urun(u.kategori(), u.ad())) + "<div><h3>" + kacis(u.ad())
                + "</h3><p>" + kacis(u.aciklama()) + "</p><p>" + kategoriEtiketi(u.kategori()) + "</p></div></li>")
                .collect(Collectors.joining("", "<ul class=\"kart\">", "</ul>"));
        return cerceve(f.ad(), menu, "<main class=\"ic\"><h1>" + kacis(f.ad()) + "</h1><p class=\"not\">"
                + kacis(f.sehir()) + "</p><p class=\"metin\">" + kacis(f.tanitim()) + "</p><h2>Ürünler</h2>" + liste + "</main>");
    }

    static String bildirimler(String menu, List<Bildirim> liste) {
        String icerik = liste.isEmpty()
                ? "<p class=\"bos\">Henüz bildirim yok. Ürün eklediğiniz kategorilerde yeni ihale açılınca burada görünür.</p>"
                : liste.stream().map(b -> "<li" + (b.okundu() ? "" : " class=\"yeni\"") + "><a href=\"/ihale/" + b.ihaleId()
                + "\">" + kacis(b.metin()) + "</a></li>").collect(Collectors.joining("", "<ul class=\"satir\" id=\"bildirimler\">", "</ul>"));
        return cerceve("Bildirimler", menu, "<main class=\"ic dar\"><h1>Bildirimler</h1>" + icerik + "</main>");
    }

    static String ihaleFormu(String menu, Map<String, String> f, String hata) {
        return form("İhale ekle", menu, "/ihale-ekle", hata,
                alan("baslik", "Başlık", "text", f, "required minlength=\"3\" maxlength=\"150\"")
                + "<div class=\"iki\">" + kategoriAlani(f) + urunTuruAlani(f) + "</div>"
                + alan("miktar", "Miktar", "number", f, "required min=\"1\" max=\"1000000\"")
                + metinAlani("aciklama", "Açıklama", f, "required minlength=\"10\" maxlength=\"2000\"")
                + metinAlani("sartlar", "Teknik şartlar (isteğe bağlı)", f, "maxlength=\"1000\"")
                + "<div class=\"iki\">" + alan("yayinTarihi", "Yayın tarihi", "date", f, "required")
                + alan("sonTarih", "Son tarih", "date", f, "required") + "</div>", "İhaleyi yayınla");
    }

    static String urunFormu(String menu, Map<String, String> f, String hata) {
        return form("Ürün ekle", menu, "/urun-ekle", hata,
                alan("ad", "Ürün adı", "text", f, "required minlength=\"2\" maxlength=\"120\"") + kategoriAlani(f)
                + metinAlani("aciklama", "Açıklama", f, "required maxlength=\"500\""), "Ürünü ekle");
    }

    static String kayitFormu(String menu, Map<String, String> f, String hata) {
        return form("Üye ol", menu, "/kayit", hata,
                "<label for=\"rol\">Hesap türü</label><select id=\"rol\" name=\"rol\" required><option value=\"\">Seçin</option>"
                + secenek("KURUM", "Kurum: ihale duyuracağım", f.get("rol"))
                + secenek("FIRMA", "Firma: ürün tanıtıp teklif vereceğim", f.get("rol")) + "</select>"
                + alan("ad", "Kurum veya firma adı", "text", f, "required minlength=\"2\" maxlength=\"120\"")
                + alan("eposta", "E-posta", "email", f, "required maxlength=\"160\"")
                + alan("sifre", "Şifre (en az 8 karakter)", "password", Map.of(), "required minlength=\"8\" maxlength=\"100\"")
                + alan("sehir", "Şehir", "text", f, "required maxlength=\"60\"")
                + metinAlani("tanitim", "Kısa tanıtım", f, "maxlength=\"1000\""), "Hesabı oluştur");
    }

    static String girisFormu(String menu, String eposta, String hata) {
        return form("Giriş yap", menu, "/giris", hata,
                alan("eposta", "E-posta", "email", Map.of("eposta", eposta), "required")
                + alan("sifre", "Şifre", "password", Map.of(), "required"), "Giriş yap");
    }

    private static String form(String baslik, String menu, String adres, String hata, String alanlar, String dugme) {
        return cerceve(baslik, menu, "<main class=\"ic form-sayfasi\"><div class=\"kutu\"><h1>" + baslik + "</h1>"
                + hataKutusu(hata) + "<form class=\"form\" method=\"post\" action=\"" + adres + "\">" + alanlar
                + "<button id=\"gonder\">" + dugme + "</button></form></div></main>");
    }

    private static String hataKutusu(String hata) {
        return hata.isEmpty() ? "" : "<p class=\"hata\" id=\"hata\" role=\"alert\">" + kacis(hata) + "</p>";
    }

    private static String alan(String ad, String etiket, String tur, Map<String, String> f, String ek) {
        return "<div><label for=\"" + ad + "\">" + etiket + "</label><input id=\"" + ad + "\" name=\"" + ad
                + "\" type=\"" + tur + "\" value=\"" + kacis(f.get(ad)) + "\" " + ek + "></div>";
    }

    private static String metinAlani(String ad, String etiket, Map<String, String> f, String ek) {
        return "<div><label for=\"" + ad + "\">" + etiket + "</label><textarea id=\"" + ad + "\" name=\"" + ad
                + "\" rows=\"5\" " + ek + ">" + kacis(f.get(ad)) + "</textarea></div>";
    }

    private static String kategoriAlani(Map<String, String> f) {
        return "<div><label for=\"kategori\">Kategori</label><select id=\"kategori\" name=\"kategori\" required>"
                + "<option value=\"\">Seçin</option>" + kategoriler(f.get("kategori")) + "</select></div>";
    }

    private static String urunTuruAlani(Map<String, String> f) {
        return "<div><label for=\"istenenUrun\">İstenen ürün</label><select id=\"istenenUrun\" name=\"istenenUrun\" required>"
                + "<option value=\"\">Seçin</option>" + Ihale.KATEGORILER.stream().map(k -> "<optgroup label=\"" + k + "\">"
                + UrunTuru.LISTE.stream().filter(u -> u.kategori().equals(k))
                .map(u -> secenek(u.ad(), u.ad() + " (" + u.birim() + ")", f.get("istenenUrun")))
                .collect(Collectors.joining()) + "</optgroup>").collect(Collectors.joining()) + "</select></div>";
    }

    private static String miktar(Ihale i) {
        return String.format(TURKCE, "%,d %s", i.miktar(), i.birim());
    }

    private static String para(BigDecimal tutar) {
        return String.format(TURKCE, "%,.2f TL", tutar);
    }

    private static String kategoriler(String secili) {
        return Ihale.KATEGORILER.stream().map(k -> secenek(k, k, secili)).collect(Collectors.joining());
    }

    private static String secenek(String deger, String etiket, String secili) {
        return "<option value=\"" + deger + "\"" + (deger.equals(secili) ? " selected" : "") + ">" + etiket + "</option>";
    }

    private static String durum(Ihale i, LocalDate bugun) {
        IhaleDurumu d = i.durum(bugun);
        return "<span class=\"durum " + d.name().toLowerCase(Locale.ROOT) + "\">" + d.etiket + "</span>";
    }

    private static String ihaleListesi(List<Ihale> liste, LocalDate bugun) {
        if (liste.isEmpty()) {
            return "<p class=\"bos\">Eşleşen ihale yok. Aramayı kısaltmayı veya filtreleri kaldırmayı deneyin.</p>";
        }
        return liste.stream().map(i -> "<li>" + foto(Gorsel.urun(i.kategori(), i.istenenUrun())) + "<div><h3><a href=\"/ihale/"
                + i.id() + "\">" + kacis(i.baslik()) + "</a></h3><p class=\"not\">" + kacis(i.kurum()) + ", "
                + kacis(i.istenenUrun()) + ", " + miktar(i) + "</p><p>" + kategoriEtiketi(i.kategori())
                + "</p></div><div class=\"sag\">" + durum(i, bugun) + "<p class=\"not\">" + kalan(i, bugun) + "</p></div></li>")
                .collect(Collectors.joining("", "<ul class=\"satir\">", "</ul>"));
    }

    private static String kalan(Ihale i, LocalDate bugun) {
        return switch (i.durum(bugun)) {
            case YAKINDA -> i.yayinTarihi().format(TARIH) + " günü açılıyor";
            case KAPALI -> i.sonTarih().format(TARIH) + " günü kapandı";
            case ACIK -> {
                long gun = ChronoUnit.DAYS.between(bugun, i.sonTarih());
                yield gun == 0 ? "Bugün son gün" : "Son " + gun + " gün";
            }
        };
    }

    private static String firmaListesi(List<Kullanici> liste) {
        if (liste.isEmpty()) {
            return "<p class=\"bos\">Henüz kayıtlı firma yok.</p>";
        }
        return liste.stream().map(f -> "<li><div><h3><a href=\"/firma/" + f.id() + "\">" + kacis(f.ad()) + "</a></h3><p>"
                + kacis(f.tanitim()) + "</p><p class=\"not\">" + kacis(f.sehir()) + "</p></div></li>")
                .collect(Collectors.joining("", "<ul class=\"kart\">", "</ul>"));
    }
}
