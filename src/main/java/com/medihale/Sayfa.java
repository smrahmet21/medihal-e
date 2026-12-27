package com.medihale;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

public final class Sayfa {

    private static final DateTimeFormatter TARIH = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("tr"));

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
                + "</a><a href=\"/firma/" + k.id() + "\">Sayfam</a><a class=\"dugme\" href=\"/urun-ekle\">Ürün ekle</a>";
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

    static String ana(String menu, List<Ihale> acik, List<Kullanici> firmalar) {
        return cerceve("Medikal ihaleler", menu, """
                <section class="kapak"><div class="ic"><h1>Medikal ihaleler ve tedarikçiler aynı yerde</h1>
                <p>Kurumlar ihalelerini duyurur, firmalar ürünlerini tanıtır ve kendi alanındaki ihalelerden haberdar olur.</p>
                <form action="/ihaleler" class="ara"><input name="q" id="ara" aria-label="İhale ara" placeholder="Eldiven, tansiyon aleti, kurum adı">
                <button id="ara-dugme">İhale ara</button></form></div></section>
                <main class="ic"><h2>Açık ihaleler</h2>%s<h2>Firmalar</h2>%s</main>
                """.formatted(ihaleListesi(acik), firmaListesi(firmalar)));
    }

    static String ihaleler(String menu, Map<String, String> s, List<Ihale> liste) {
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
                """.formatted(kacis(s.get("q")), kategoriler(s.get("kategori")), durumlar, liste.size(), ihaleListesi(liste)));
    }

    static String ihale(String menu, Ihale i) {
        return cerceve(i.baslik(), menu, """
                <main class="ic dar"><p>%s</p><h1 id="baslik">%s</h1><p class="not">%s, %s</p><p class="metin">%s</p>
                <dl><div><dt>Yayın tarihi</dt><dd>%s</dd></div><div><dt>Son tarih</dt><dd>%s</dd></div></dl>
                <p><a href="/ihaleler">Tüm ihaleler</a></p></main>
                """.formatted(durum(i), kacis(i.baslik()), kacis(i.kurum()), kacis(i.kategori()), kacis(i.aciklama()),
                i.yayinTarihi().format(TARIH), i.sonTarih().format(TARIH)));
    }

    static String firmalar(String menu, List<Kullanici> liste) {
        return cerceve("Firmalar", menu, "<main class=\"ic\"><h1>Firmalar</h1>" + firmaListesi(liste) + "</main>");
    }

    static String firma(String menu, Kullanici f, List<Urun> urunler) {
        String liste = urunler.isEmpty() ? "<p class=\"bos\">Bu firma henüz ürün eklemedi.</p>"
                : urunler.stream().map(u -> "<li><h3>" + kacis(u.ad()) + "</h3><p>" + kacis(u.aciklama())
                + "</p><p class=\"not\">" + kacis(u.kategori()) + "</p></li>")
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
                + kategoriAlani(f)
                + metinAlani("aciklama", "Açıklama", f, "required minlength=\"10\" maxlength=\"2000\"")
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
                + secenek("FIRMA", "Firma: ürün tanıtacağım", f.get("rol")) + "</select>"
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
        return cerceve(baslik, menu, "<main class=\"ic dar\"><h1>" + baslik + "</h1>"
                + (hata.isEmpty() ? "" : "<p class=\"hata\" id=\"hata\" role=\"alert\">" + kacis(hata) + "</p>")
                + "<form class=\"form\" method=\"post\" action=\"" + adres + "\">" + alanlar
                + "<button id=\"gonder\">" + dugme + "</button></form></main>");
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

    private static String kategoriler(String secili) {
        return Ihale.KATEGORILER.stream().map(k -> secenek(k, k, secili)).collect(Collectors.joining());
    }

    private static String secenek(String deger, String etiket, String secili) {
        return "<option value=\"" + deger + "\"" + (deger.equals(secili) ? " selected" : "") + ">" + etiket + "</option>";
    }

    private static String durum(Ihale i) {
        IhaleDurumu d = i.durum(LocalDate.now());
        return "<span class=\"durum " + d.name().toLowerCase(Locale.ROOT) + "\">" + d.etiket + "</span>";
    }

    private static String ihaleListesi(List<Ihale> liste) {
        if (liste.isEmpty()) {
            return "<p class=\"bos\">Eşleşen ihale yok. Aramayı kısaltmayı veya filtreleri kaldırmayı deneyin.</p>";
        }
        return liste.stream().map(i -> "<li><div><h3><a href=\"/ihale/" + i.id() + "\">" + kacis(i.baslik())
                + "</a></h3><p class=\"not\">" + kacis(i.kurum()) + ", " + kacis(i.kategori()) + "</p></div><div class=\"sag\">"
                + durum(i) + "<p class=\"not\">" + kalan(i) + "</p></div></li>")
                .collect(Collectors.joining("", "<ul class=\"satir\">", "</ul>"));
    }

    private static String kalan(Ihale i) {
        LocalDate bugun = LocalDate.now();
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
        return liste.stream().map(f -> "<li><h3><a href=\"/firma/" + f.id() + "\">" + kacis(f.ad()) + "</a></h3><p>"
                + kacis(f.tanitim()) + "</p><p class=\"not\">" + kacis(f.sehir()) + "</p></li>")
                .collect(Collectors.joining("", "<ul class=\"kart\">", "</ul>"));
    }
}
