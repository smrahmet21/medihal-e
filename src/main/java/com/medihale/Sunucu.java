package com.medihale;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

public class Sunucu implements AutoCloseable {

    private static final int EN_BUYUK_FORM = 64 * 1024;

    private final Veritabani vt;
    private final KullaniciServisi kullanicilar;
    private final IhaleServisi ihaleler;
    private final UrunDeposu urunler;
    private final BildirimServisi bildirimler;
    private final TeklifServisi teklifler;
    private final Clock saat;
    private final HttpServer http;
    private final ExecutorService isciler = Executors.newFixedThreadPool(8);
    private final Map<String, Long> oturumlar = new ConcurrentHashMap<>();
    private final List<String> hatalar = new CopyOnWriteArrayList<>();

    public Sunucu(Veritabani vt, int port, boolean ornekVeri) throws IOException {
        this(vt, port, ornekVeri, Clock.systemDefaultZone());
    }

    public Sunucu(Veritabani vt, int port, boolean ornekVeri, Clock saat) throws IOException {
        this.vt = vt;
        this.saat = saat;
        kullanicilar = new KullaniciServisi(vt);
        urunler = new UrunDeposu(vt);
        bildirimler = new BildirimServisi(vt);
        ihaleler = new IhaleServisi(new JdbcIhaleDeposu(vt), bildirimler::yeniIhale);
        teklifler = new TeklifServisi(vt, ihaleler, urunler, bildirimler, saat);
        if (ornekVeri) {
            OrnekVeri.yukle(kullanicilar, urunler, ihaleler, gun -> new TeklifServisi(vt, ihaleler, urunler, bildirimler,
                    Clock.fixed(gun.atStartOfDay(saat.getZone()).toInstant(), saat.getZone())), bugun());
        }
        http = HttpServer.create(new InetSocketAddress(port), 0);
        http.setExecutor(isciler);
        http.createContext("/", this::karsila);
    }

    public void baslat() {
        http.start();
    }

    public int port() {
        return http.getAddress().getPort();
    }

    public List<String> hatalar() {
        return List.copyOf(hatalar);
    }

    @Override
    public void close() {
        http.stop(0);
        isciler.shutdownNow();
        vt.close();
    }

    private void karsila(HttpExchange x) throws IOException {
        try (x) {
            try {
                yonlendir(x);
            } catch (KuralHatasi e) {
                html(x, 400, Sayfa.mesaj(ust(x), "İstek işlenemedi", e.getMessage()));
            } catch (RuntimeException e) {
                hatalar.add(x.getRequestMethod() + " " + x.getRequestURI().getPath() + " -> " + e);
                e.printStackTrace();
                html(x, 500, Sayfa.mesaj("", "Bir hata oluştu", "Sayfa açılamadı. Lütfen tekrar deneyin."));
            }
        }
    }

    private void yonlendir(HttpExchange x) throws IOException {
        String yol = x.getRequestURI().getPath();
        String istek = x.getRequestMethod() + " " + yol;
        switch (istek) {
            case "GET /" -> html(x, 200, Sayfa.ana(ust(x),
                    ihaleler.ara("", "", IhaleDurumu.ACIK, bugun()), kullanicilar.firmalar(), bugun()));
            case "GET /ihaleler" -> ihaleListesi(x);
            case "GET /ihale-ekle" -> {
                if (rolGerekli(x, Rol.KURUM).isPresent()) {
                    html(x, 200, Sayfa.ihaleFormu(ust(x), Map.of(), ""));
                }
            }
            case "POST /ihale-ekle" -> ihaleEkle(x);
            case "GET /firmalar" -> html(x, 200, Sayfa.firmalar(ust(x), kullanicilar.firmalar()));
            case "GET /urun-ekle" -> {
                if (rolGerekli(x, Rol.FIRMA).isPresent()) {
                    html(x, 200, Sayfa.urunFormu(ust(x), Map.of(), ""));
                }
            }
            case "POST /urun-ekle" -> urunEkle(x);
            case "GET /bildirimler" -> bildirimListesi(x);
            case "GET /tekliflerim" -> tekliflerim(x);
            case "GET /kayit" -> html(x, 200, Sayfa.kayitFormu(ust(x), Map.of(), ""));
            case "POST /kayit" -> kayit(x);
            case "GET /giris" -> html(x, 200, Sayfa.girisFormu(ust(x), "", ""));
            case "POST /giris" -> giris(x);
            case "POST /cikis" -> cikis(x);
            case "GET /api/ihaleler" -> apiIhaleler(x);
            case "GET /saglik" -> saglik(x);
            case "GET /stil.css" -> stil(x);
            default -> ayrinti(x, yol);
        }
    }

    private void ayrinti(HttpExchange x, String yol) throws IOException {
        String yontem = x.getRequestMethod();
        if (yontem.equals("POST") && yol.matches("/ihale/\\d{1,18}/(teklif|teklif-cek|kazanan)")) {
            teklifIslemi(x, yol);
            return;
        }
        if (yontem.equals("GET") && yol.matches("/teklif/[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}")) {
            teklifAyrintisi(x, UUID.fromString(yol.substring(8)));
            return;
        }
        if (yontem.equals("GET") && yol.matches("/gorsel/[a-z-]{1,40}\\.jpg")) {
            gorsel(x, yol);
            return;
        }
        if (yontem.equals("GET") && yol.matches("/(ihale|firma)/\\d{1,18}")) {
            long id = Long.parseLong(yol.substring(yol.lastIndexOf('/') + 1));
            if (yol.startsWith("/ihale/")) {
                Optional<Ihale> ihale = ihaleler.bul(id);
                if (ihale.isPresent()) {
                    ihaleSayfasi(x, 200, ihale.get(), Map.of(), "");
                    return;
                }
            } else {
                Optional<Kullanici> firma = kullanicilar.bul(id).filter(k -> k.rol() == Rol.FIRMA);
                if (firma.isPresent()) {
                    html(x, 200, Sayfa.firma(ust(x), firma.get(), urunler.firmaninUrunleri(id)));
                    return;
                }
            }
        }
        bulunamadi(x);
    }

    private void bulunamadi(HttpExchange x) throws IOException {
        html(x, 404, Sayfa.mesaj(ust(x), "Sayfa bulunamadı", "Aradığınız kayıt silinmiş ya da adres yanlış olabilir."));
    }

    private void ihaleSayfasi(HttpExchange x, int kod, Ihale i, Map<String, String> f, String hata) throws IOException {
        String bolum = oturum(x).map(k -> teklifBolumu(k, i, f, hata)).orElseGet(() -> Sayfa.ziyaretciTeklifi(i, bugun()));
        html(x, kod, Sayfa.ihale(ust(x), i, bugun(), bolum));
    }

    private String teklifBolumu(Kullanici k, Ihale i, Map<String, String> f, String hata) {
        if (k.rol() == Rol.FIRMA) {
            return Sayfa.firmaTeklifi(i, teklifler.uygunUrunler(k, i), teklifler.firmaninTeklifi(k, i),
                    teklifler.onerilenAralik(k, i), bugun(), f, hata);
        }
        return teklifler.teklifSayisi(k, i)
                .map(sayi -> Sayfa.kurumTeklifleri(i, sayi, teklifler.gelenTeklifler(k, i), bugun(), hata)).orElse("");
    }

    private void teklifIslemi(HttpExchange x, String yol) throws IOException {
        String[] parca = yol.split("/");
        String islem = parca[3];
        Optional<Kullanici> k = rolGerekli(x, islem.equals("kazanan") ? Rol.KURUM : Rol.FIRMA);
        if (k.isEmpty()) {
            return;
        }
        Optional<Ihale> bulunan = ihaleler.bul(Long.parseLong(parca[2]));
        if (bulunan.isEmpty()) {
            bulunamadi(x);
            return;
        }
        Ihale i = bulunan.get();
        Map<String, String> f = form(x);
        try {
            switch (islem) {
                case "teklif" -> teklifler.ver(k.get(), i, tamSayi(f.get("urunId"), "Bir ürün seçin."),
                        Teklif.fiyat(f.get("birimFiyat")),
                        tamSayi(f.get("teslimGunu"), "Teslim süresini gün olarak yazın."), f.get("aciklama"));
                case "teklif-cek" -> teklifler.geriCek(k.get(), i);
                default -> teklifler.kazananSec(k.get(), i, f.get("teklif"));
            }
            git(x, "/ihale/" + i.id());
        } catch (KuralHatasi e) {
            ihaleSayfasi(x, 400, i, f, e.getMessage());
        }
    }

    private void teklifAyrintisi(HttpExchange x, UUID id) throws IOException {
        Optional<Kullanici> k = oturum(x);
        if (k.isEmpty()) {
            git(x, "/giris");
            return;
        }
        Optional<Teklif> teklif = teklifler.bul(k.get(), id);
        if (teklif.isEmpty()) {
            bulunamadi(x);
            return;
        }
        html(x, 200, Sayfa.teklif(ust(x), teklif.get(), ihaleler.bul(teklif.get().ihaleId()).orElseThrow()));
    }

    private void tekliflerim(HttpExchange x) throws IOException {
        Optional<Kullanici> firma = rolGerekli(x, Rol.FIRMA);
        if (firma.isPresent()) {
            List<Teklif> liste = teklifler.firmaninTeklifleri(firma.get());
            Map<Long, Ihale> ilgili = liste.stream()
                    .collect(Collectors.toMap(Teklif::ihaleId, t -> ihaleler.bul(t.ihaleId()).orElseThrow()));
            html(x, 200, Sayfa.tekliflerim(ust(x), liste, ilgili, bugun()));
        }
    }

    private void ihaleListesi(HttpExchange x) throws IOException {
        Map<String, String> s = coz(x.getRequestURI().getRawQuery());
        html(x, 200, Sayfa.ihaleler(ust(x), s, ara(s), bugun()));
    }

    private List<Ihale> ara(Map<String, String> s) {
        IhaleDurumu durum = null;
        String istenen = s.getOrDefault("durum", "");
        for (IhaleDurumu d : IhaleDurumu.values()) {
            if (d.name().equals(istenen)) {
                durum = d;
            }
        }
        return ihaleler.ara(s.getOrDefault("q", ""), s.getOrDefault("kategori", ""), durum, bugun());
    }

    private void ihaleEkle(HttpExchange x) throws IOException {
        Optional<Kullanici> kurum = rolGerekli(x, Rol.KURUM);
        if (kurum.isEmpty()) {
            return;
        }
        Map<String, String> f = form(x);
        try {
            long id = ihaleler.ekle(new Ihale(0, kurum.get().id(), kurum.get().ad(), f.get("baslik"),
                    f.get("kategori"), f.get("istenenUrun"),
                    tamSayi(f.get("miktar"), "Miktar 1 ile 1.000.000 arasında tam sayı olmalı."), f.get("sartlar"),
                    f.get("aciklama"), tarih(f.get("yayinTarihi")), tarih(f.get("sonTarih"))));
            git(x, "/ihale/" + id);
        } catch (KuralHatasi e) {
            html(x, 400, Sayfa.ihaleFormu(ust(x), f, e.getMessage()));
        }
    }

    private void urunEkle(HttpExchange x) throws IOException {
        Optional<Kullanici> firma = rolGerekli(x, Rol.FIRMA);
        if (firma.isEmpty()) {
            return;
        }
        Map<String, String> f = form(x);
        try {
            urunler.ekle(new Urun(0, firma.get().id(), f.get("ad"), f.get("kategori"), f.get("aciklama")));
            git(x, "/firma/" + firma.get().id());
        } catch (KuralHatasi e) {
            html(x, 400, Sayfa.urunFormu(ust(x), f, e.getMessage()));
        }
    }

    private void bildirimListesi(HttpExchange x) throws IOException {
        Optional<Kullanici> firma = rolGerekli(x, Rol.FIRMA);
        if (firma.isEmpty()) {
            return;
        }
        List<Bildirim> liste = bildirimler.listele(firma.get().id());
        bildirimler.hepsiniOkunduYap(firma.get().id());
        html(x, 200, Sayfa.bildirimler(ust(x), liste));
    }

    private void kayit(HttpExchange x) throws IOException {
        Map<String, String> f = form(x);
        Rol rol = switch (f.getOrDefault("rol", "")) {
            case "KURUM" -> Rol.KURUM;
            case "FIRMA" -> Rol.FIRMA;
            default -> null;
        };
        try {
            long id = kullanicilar.kaydet(rol, f.get("ad"), f.get("eposta"), f.get("sifre"),
                    f.get("sehir"), f.get("tanitim"));
            oturumAc(x, id);
            git(x, rol == Rol.FIRMA ? "/firma/" + id : "/ihale-ekle");
        } catch (KuralHatasi e) {
            html(x, 400, Sayfa.kayitFormu(ust(x), f, e.getMessage()));
        }
    }

    private void giris(HttpExchange x) throws IOException {
        Map<String, String> f = form(x);
        Optional<Kullanici> k = kullanicilar.girisYap(f.get("eposta"), f.get("sifre"));
        if (k.isEmpty()) {
            html(x, 401, Sayfa.girisFormu(ust(x), f.getOrDefault("eposta", ""), "E-posta veya şifre hatalı."));
            return;
        }
        oturumAc(x, k.get().id());
        git(x, "/");
    }

    private void cikis(HttpExchange x) throws IOException {
        String anahtar = cerez(x);
        if (anahtar != null) {
            oturumlar.remove(anahtar);
        }
        x.getResponseHeaders().add("Set-Cookie", "oturum=; Path=/; Max-Age=0; HttpOnly; SameSite=Lax");
        git(x, "/");
    }

    private void apiIhaleler(HttpExchange x) throws IOException {
        List<Map<String, Object>> liste = ara(coz(x.getRequestURI().getRawQuery())).stream().map(i -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", i.id());
            m.put("baslik", i.baslik());
            m.put("kurum", i.kurum());
            m.put("kategori", i.kategori());
            m.put("istenenUrun", i.istenenUrun());
            m.put("miktar", i.miktar());
            m.put("birim", i.birim());
            m.put("durum", i.durum(bugun()).name());
            m.put("yayinTarihi", i.yayinTarihi().toString());
            m.put("sonTarih", i.sonTarih().toString());
            return m;
        }).toList();
        json(x, liste);
    }

    private void saglik(HttpExchange x) throws IOException {
        ihaleler.bul(0);
        json(x, Map.of("durum", "calisiyor", "surum", Uygulama.ayar("SURUM", Uygulama.ayar("RENDER_GIT_COMMIT", "yerel"))));
    }

    private void stil(HttpExchange x) throws IOException {
        try (InputStream css = Sunucu.class.getResourceAsStream("/stil.css")) {
            yaz(x, 200, "text/css; charset=utf-8", css.readAllBytes());
        }
    }

    private void gorsel(HttpExchange x, String yol) throws IOException {
        try (InputStream foto = Sunucu.class.getResourceAsStream(yol)) {
            if (foto == null) {
                bulunamadi(x);
                return;
            }
            x.getResponseHeaders().set("Cache-Control", "public, max-age=86400");
            yaz(x, 200, "image/jpeg", foto.readAllBytes());
        }
    }

    private Optional<Kullanici> rolGerekli(HttpExchange x, Rol rol) throws IOException {
        Optional<Kullanici> k = oturum(x);
        if (k.isEmpty()) {
            git(x, "/giris");
            return Optional.empty();
        }
        if (k.get().rol() != rol) {
            html(x, 403, Sayfa.mesaj(ust(x), "Bu sayfaya erişiminiz yok",
                    rol == Rol.KURUM ? "Bu bölüm kurum hesapları içindir."
                            : "Bu bölüm firma hesapları içindir."));
            return Optional.empty();
        }
        return k;
    }

    private String ust(HttpExchange x) {
        return oturum(x).map(k -> Sayfa.menu(k, k.rol() == Rol.FIRMA ? bildirimler.okunmamisSayisi(k.id()) : 0))
                .orElseGet(Sayfa::ziyaretciMenusu);
    }

    private Optional<Kullanici> oturum(HttpExchange x) {
        String anahtar = cerez(x);
        Long id = anahtar == null ? null : oturumlar.get(anahtar);
        return id == null ? Optional.empty() : kullanicilar.bul(id);
    }

    private void oturumAc(HttpExchange x, long id) {
        byte[] rastgele = new byte[32];
        new SecureRandom().nextBytes(rastgele);
        String anahtar = HexFormat.of().formatHex(rastgele);
        oturumlar.put(anahtar, id);
        x.getResponseHeaders().add("Set-Cookie", "oturum=" + anahtar + "; Path=/; HttpOnly; SameSite=Lax");
    }

    private static String cerez(HttpExchange x) {
        for (String satir : x.getRequestHeaders().getOrDefault("Cookie", List.of())) {
            for (String c : satir.split(";")) {
                if (c.strip().startsWith("oturum=")) {
                    return c.strip().substring(7);
                }
            }
        }
        return null;
    }

    private LocalDate bugun() {
        return LocalDate.now(saat);
    }

    private static int tamSayi(String metin, String hata) {
        String temiz = metin == null ? "" : metin.strip();
        if (!temiz.matches("\\d{1,9}")) {
            throw new KuralHatasi(hata);
        }
        return Integer.parseInt(temiz);
    }

    private static LocalDate tarih(String metin) {
        if (metin == null || metin.isBlank()) {
            return null;
        }
        try {
            LocalDate t = LocalDate.parse(metin.strip());
            if (t.getYear() < 2000 || t.getYear() > 2100) {
                throw new KuralHatasi("Tarih 2000 ile 2100 yılları arasında olmalı.");
            }
            return t;
        } catch (DateTimeParseException e) {
            throw new KuralHatasi("Tarih geçerli değil.");
        }
    }

    private static Map<String, String> form(HttpExchange x) throws IOException {
        byte[] veri = x.getRequestBody().readNBytes(EN_BUYUK_FORM + 1);
        if (veri.length > EN_BUYUK_FORM) {
            throw new KuralHatasi("Gönderilen form çok büyük.");
        }
        return coz(new String(veri, StandardCharsets.UTF_8));
    }

    private static Map<String, String> coz(String ham) {
        Map<String, String> sonuc = new HashMap<>();
        if (ham == null) {
            return sonuc;
        }
        for (String cift : ham.split("&")) {
            int e = cift.indexOf('=');
            if (e > 0) {
                try {
                    sonuc.put(URLDecoder.decode(cift.substring(0, e), StandardCharsets.UTF_8),
                            URLDecoder.decode(cift.substring(e + 1), StandardCharsets.UTF_8));
                } catch (IllegalArgumentException hata) {
                    throw new KuralHatasi("Adres ya da form geçerli değil.");
                }
            }
        }
        return sonuc;
    }

    private static void git(HttpExchange x, String adres) throws IOException {
        x.getResponseHeaders().set("Location", adres);
        x.sendResponseHeaders(303, -1);
    }

    private static void html(HttpExchange x, int kod, String icerik) throws IOException {
        yaz(x, kod, "text/html; charset=utf-8", icerik.getBytes(StandardCharsets.UTF_8));
    }

    private static void json(HttpExchange x, Object veri) throws IOException {
        yaz(x, 200, "application/json; charset=utf-8", new ObjectMapper().writeValueAsBytes(veri));
    }

    private static void yaz(HttpExchange x, int kod, String tur, byte[] veri) throws IOException {
        x.getResponseHeaders().set("Content-Type", tur);
        x.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        x.sendResponseHeaders(kod, veri.length);
        x.getResponseBody().write(veri);
    }
}
