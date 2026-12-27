package com.medihale.ajan;

import java.io.IOException;
import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.stream.Collectors;

public class SiteIstemcisi {

    private final String adres;
    private final HttpClient istemci = HttpClient.newBuilder().cookieHandler(new CookieManager())
            .followRedirects(HttpClient.Redirect.NEVER).build();

    public SiteIstemcisi(String adres) {
        this.adres = adres;
    }

    public HttpResponse<String> getir(String yol) throws IOException, InterruptedException {
        return calistir(HttpRequest.newBuilder(URI.create(adres + yol)));
    }

    public HttpResponse<String> gonder(String yol, Map<String, String> form) throws IOException, InterruptedException {
        String govde = form.entrySet().stream()
                .map(e -> kodla(e.getKey()) + "=" + kodla(e.getValue())).collect(Collectors.joining("&"));
        return calistir(HttpRequest.newBuilder(URI.create(adres + yol))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(govde)));
    }

    public static String kodla(String metin) {
        return URLEncoder.encode(metin, StandardCharsets.UTF_8);
    }

    private HttpResponse<String> calistir(HttpRequest.Builder istek) throws IOException, InterruptedException {
        return istemci.send(istek.timeout(Duration.ofSeconds(20)).build(), HttpResponse.BodyHandlers.ofString());
    }
}
