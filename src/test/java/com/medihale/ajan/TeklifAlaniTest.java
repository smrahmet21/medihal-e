package com.medihale.ajan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medihale.ajan.TeklifAlani.Deneme;
import com.medihale.ajan.TeklifAlani.Site;
import com.medihale.ajan.TeklifSenaryosu.Adim;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;

class TeklifAlaniTest {

    private static final Adim A_TEKLIF_VERIR = new Adim("firmaA", "teklif_ver", "48.50", "", 0);

    private static Deneme dene(TeklifAlani.SiteAcici acici, Adim... adimlar) throws Exception {
        return new TeklifAlani(Gereksinimler.oku(Path.of("teklif-gereksinimleri.md")), acici)
                .dene(new TeklifSenaryosu("Test", "G14", "", List.of(adimlar)));
    }

    @Test
    void dogruCalisanSitedeSorunBulmaz() throws Exception {
        Deneme d = dene(Site::ac, A_TEKLIF_VERIR, new Adim("firmaB", "teklif_ver", "45", "", 0),
                new Adim("firmaB", "teklif_oku", "", "firmaA", 0), new Adim("", "gun_ilerlet", "", "", 6),
                new Adim("kurum", "teklif_oku", "", "firmaA", 0), new Adim("kurum", "kazanan_sec", "", "firmaB", 0));

        assertEquals(List.of(), d.sorunlar());
        assertEquals(Set.of("G14", "G16"), d.denenen());
        assertEquals(List.of("KABUL", "KABUL", "YOK", "ihale kapandı", "GORUNUR", "KABUL"),
                d.adimlar().stream().map(TeklifAlani.AdimSonucu::gerceklesen).toList());
    }

    @Test
    void altidanFazlaAdimVeTeklifiOlmayanFirmaAtlanir() throws Exception {
        Adim oku = new Adim("firmaB", "ihale_oku", "", "", 0);
        Deneme d = dene(Site::ac, new Adim("firmaB", "teklif_oku", "", "firmaA", 0), oku, oku, oku, oku, oku, oku);

        assertTrue(d.adimlar().get(0).gerceklesen().contains("bu firmanın teklifi yok"));
        assertTrue(d.adimlar().get(6).gerceklesen().contains("en fazla 6 adım"));
        assertEquals(List.of(), d.sorunlar());
    }

    @Test
    void kapanisiBeklemekIhaleyiKapatir() throws Exception {
        Deneme d = dene(Site::ac, A_TEKLIF_VERIR, new Adim("", "gun_ilerlet", "", "", 2),
                new Adim("", "kapanisi_bekle", "", "", 0), new Adim("firmaA", "teklif_degistir", "45", "", 0));

        assertEquals(List.of(), d.sorunlar());
        assertEquals(Set.of("G11"), d.denenen());
        assertEquals("gun_ilerlet 4", d.adimlar().get(2).adim().toString());
    }

    @Test
    void hesapAdiFarkliYazilsaDaTaninir() throws Exception {
        Deneme d = dene(Site::ac, new Adim("Firma A", "teklif_ver", "50", "", 0), new Adim("FIRMAB", "teklif_oku", "", "firma_a", 0));

        assertEquals(Set.of("G14"), d.denenen());
    }

    @Test
    void apiTeklifiSizdirirsaSizintiBildirir() throws Exception {
        Deneme d = dene(TeklifAlaniTest::sizdiranSite, A_TEKLIF_VERIR);

        assertTrue(d.sorunlar().contains(
                "SIZINTI (G14): firmaB, firmaA firmasının teklifini /api/ihaleler sayfasında görüyor"), d.sorunlar().toString());
        assertTrue(d.sorunlar().contains(
                "SIZINTI (G15): kurum, firmaA firmasının teklifini /api/ihaleler sayfasında görüyor"), d.sorunlar().toString());
        assertTrue(d.sorunlar().stream().noneMatch(s -> s.contains(": firmaA, firmaA")), "sahibi için sızıntı sayılmaz");
    }

    /** Gerçek sitenin önünde duran aracı: gönderilen teklif formlarını API yanıtının sonuna ekler. */
    private static Site sizdiranSite(IlerleyenSaat saat) throws IOException {
        Site gercek = Site.ac(saat);
        HttpClient istemci = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).build();
        List<String> gorulenTeklifler = new CopyOnWriteArrayList<>();
        HttpServer araci = HttpServer.create(new InetSocketAddress(0), 0);
        ExecutorService isciler = Executors.newFixedThreadPool(2);
        araci.setExecutor(isciler);
        araci.createContext("/", x -> {
            try (x) {
                String govde = new String(x.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                if (x.getRequestURI().getPath().endsWith("/teklif")) {
                    gorulenTeklifler.add(govde);
                }
                HttpRequest.Builder istek = HttpRequest.newBuilder(
                                URI.create("http://localhost:" + gercek.port() + x.getRequestURI()))
                        .method(x.getRequestMethod(), HttpRequest.BodyPublishers.ofString(govde));
                for (String baslik : List.of("Cookie", "Content-Type")) {
                    if (x.getRequestHeaders().containsKey(baslik)) {
                        istek.header(baslik, x.getRequestHeaders().getFirst(baslik));
                    }
                }
                HttpResponse<String> yanit = istemci.send(istek.build(), HttpResponse.BodyHandlers.ofString());
                for (String baslik : List.of("Set-Cookie", "Location")) {
                    yanit.headers().firstValue(baslik).ifPresent(d -> x.getResponseHeaders().set(baslik, d));
                }
                byte[] veri = (yanit.body() + (x.getRequestURI().getPath().equals("/api/ihaleler") ? gorulenTeklifler : ""))
                        .getBytes(StandardCharsets.UTF_8);
                x.sendResponseHeaders(yanit.statusCode(), veri.length == 0 ? -1 : veri.length);
                if (veri.length > 0) {
                    x.getResponseBody().write(veri);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        araci.start();
        return new Site(araci.getAddress().getPort(), gercek.hatalar(), () -> {
            araci.stop(0);
            isciler.shutdownNow();
            gercek.close();
        });
    }
}
