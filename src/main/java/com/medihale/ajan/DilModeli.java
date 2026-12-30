package com.medihale.ajan;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class DilModeli {

    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient istemci = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(20)).build();
    private final String adres;
    private final String model;
    private final String anahtar;

    public DilModeli(String adres, String model, String anahtar) {
        this.adres = adres;
        this.model = model;
        this.anahtar = anahtar;
    }

    public String model() {
        return model;
    }

    /** Şema verilirse yanıt o şemaya uyan JSON olur, null ise düz metindir. */
    public String sor(String gorev, String girdi, JsonNode sema) throws IOException, InterruptedException {
        ObjectNode istek = json.createObjectNode().put("model", model).put("temperature", 0.4);
        istek.putArray("messages")
                .add(json.createObjectNode().put("role", "system").put("content", gorev))
                .add(json.createObjectNode().put("role", "user").put("content", girdi));
        // Yavaş CI makinesi saniyede 2-3 token üretebilir; sınırlar, yanıt yarıda kesilip baştan denenmesin diye seçildi.
        istek.put("max_tokens", sema == null ? 300 : 2000);
        if (sema != null) {
            istek.putObject("response_format").put("type", "json_schema")
                    .putObject("json_schema").put("name", "senaryolar").set("schema", sema);
        }
        HttpResponse<String> yanit = istemci.send(HttpRequest.newBuilder(URI.create(adres + "/chat/completions"))
                .timeout(Duration.ofMinutes(18))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + anahtar)
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(istek))).build(),
                HttpResponse.BodyHandlers.ofString());
        if (yanit.statusCode() != 200) {
            throw new IOException("Dil modeli " + yanit.statusCode() + " döndürdü");
        }
        JsonNode icerik = json.readTree(yanit.body()).at("/choices/0/message/content");
        if (icerik.asText().isBlank()) {
            throw new IOException("Dil modeli boş yanıt verdi");
        }
        return icerik.asText();
    }
}
