package com.medihale.ajan;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Üret, çalıştır, eksik kalan kurala bak, geri bildirimle yeniden üret. */
final class KesifDongusu<S, D> {

    static final int EN_COK_TUR = 3;
    /** Bu süre dolduysa yeni tur başlamaz, deneyemediği kurallar rapora uyarı olarak yazılır. */
    private static final Duration YENI_TUR_SINIRI = Duration.ofMinutes(10);
    private static final int MODEL_DENEMESI = 3;
    private static final int TURDAKI_EN_COK_SENARYO = 15;

    record Tur(int no, Set<String> istenen, int senaryo, Set<String> eklenen) {
    }

    /** eksikNotu: denenemeyen kurallar için yapılan ama tutturamayan denemeler. */
    record Kesif<D>(List<D> denemeler, List<Tur> turlar, Set<String> eksik, String eksikNotu) {
    }

    private final DilModeli model;
    private final DenemeAlani<S, D> alan;
    private final String ekBilgi;
    private final ObjectMapper json = new ObjectMapper();

    KesifDongusu(DilModeli model, DenemeAlani<S, D> alan, String ekBilgi) {
        this.model = model;
        this.alan = alan;
        this.ekBilgi = ekBilgi;
    }

    Kesif<D> calistir() throws IOException, InterruptedException {
        Map<String, D> denemeler = new LinkedHashMap<>();
        Set<String> eksik = new LinkedHashSet<>(alan.gereksinimler().numaralar());
        List<Tur> turlar = new ArrayList<>();
        Instant sonBaslangic = Instant.now().plus(YENI_TUR_SINIRI);
        for (int no = 1; no <= EN_COK_TUR && !eksik.isEmpty() && Instant.now().isBefore(sonBaslangic); no++) {
            Set<String> istenen = new LinkedHashSet<>(eksik);
            Set<String> eklenen = new LinkedHashSet<>();
            int sayi = 0;
            for (S senaryo : uret(istenen, denemeler.values())) {
                if (denemeler.containsKey(alan.anahtar(senaryo))) {
                    continue;
                }
                D deneme = alan.dene(senaryo);
                denemeler.put(alan.anahtar(senaryo), deneme);
                sayi++;
                for (String kural : alan.denenen(deneme)) {
                    if (eksik.remove(kural)) {
                        eklenen.add(kural);
                    }
                }
            }
            turlar.add(new Tur(no, istenen, sayi, eklenen));
            System.out.println("Tur " + no + ": " + sayi + " senaryo, yeni denenen " + eklenen + ", eksik " + eksik);
        }
        return new Kesif<>(List.copyOf(denemeler.values()), turlar, eksik, alan.geriBildirim(denemeler.values(), eksik));
    }

    /** Modeli, istenen her kural için tam bir senaryo yazmak zorunda bırakır. */
    private ObjectNode sema(Set<String> istenen) throws JsonProcessingException {
        ObjectNode sema = json.createObjectNode().put("type", "object");
        sema.putArray("required").add("senaryolar");
        ObjectNode senaryolar = sema.putObject("properties").putObject("senaryolar").put("type", "object");
        ObjectNode kurallar = senaryolar.putObject("properties");
        ArrayNode zorunlu = senaryolar.putArray("required");
        for (String kural : istenen) {
            ObjectNode senaryo = (ObjectNode) json.readTree(alan.senaryoSemasi());
            ObjectNode alanlar = json.createObjectNode();
            alanlar.putObject("gereksinim").put("type", "string").putArray("enum").add(kural);
            alanlar.setAll((ObjectNode) senaryo.get("properties"));
            senaryo.set("properties", alanlar);
            ((ArrayNode) senaryo.get("required")).add("gereksinim");
            kurallar.set(kural, senaryo);
            zorunlu.add(kural);
        }
        return sema;
    }

    private List<S> uret(Set<String> istenen, Collection<D> oncekiler) throws InterruptedException {
        String onceki = alan.geriBildirim(oncekiler, istenen);
        String girdi = "Gereksinimler:\n" + alan.gereksinimler().metin() + "\n" + ekBilgi + "\n"
                + (onceki.isEmpty() ? "" : "Önceki denemelerin:\n" + onceki + "Bunları tekrarlama, farklı bir şey dene.\n")
                + "\n" + alan.istek(istenen);
        for (int i = 1; i <= MODEL_DENEMESI; i++) {
            try {
                List<S> senaryolar = new ArrayList<>();
                for (JsonNode n : json.readTree(model.sor(alan.gorev(), girdi, sema(istenen))).path("senaryolar")) {
                    S senaryo = alan.ayikla(n);
                    if (senaryo != null && senaryolar.size() < TURDAKI_EN_COK_SENARYO) {
                        senaryolar.add(senaryo);
                    }
                }
                if (!senaryolar.isEmpty()) {
                    return senaryolar;
                }
                System.out.println(i + ". denemede model senaryo üretmedi");
            } catch (JsonProcessingException e) {
                System.out.println(i + ". denemede model geçerli JSON üretmedi");
            } catch (IOException e) {
                System.out.println(i + ". denemede modele ulaşılamadı: " + e.getMessage());
                Thread.sleep(3000);
            }
        }
        return List.of();
    }
}
