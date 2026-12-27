package com.medihale.ajan;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Sırayla hazır yanıt verir. Yanıtları bitince boş senaryo listesi döndürür. */
class SahteModel extends DilModeli {

    final Deque<String> ihaleYanitlari = new ArrayDeque<>();
    final Deque<String> teklifYanitlari = new ArrayDeque<>();
    final List<String> ihaleIstekleri = new ArrayList<>();
    final List<JsonNode> ihaleSemalari = new ArrayList<>();
    final List<String> yorumIstekleri = new ArrayList<>();

    SahteModel() {
        super("http://localhost:1", "sahte-model", "");
    }

    @Override
    public String sor(String gorev, String girdi, JsonNode sema) {
        if (sema == null) {
            yorumIstekleri.add(girdi);
            return "Modelin yorumu";
        }
        boolean teklif = gorev.contains("kapalı teklif");
        if (!teklif) {
            ihaleIstekleri.add(girdi);
            ihaleSemalari.add(sema);
        }
        String yanit = (teklif ? teklifYanitlari : ihaleYanitlari).poll();
        return yanit == null ? "{\"senaryolar\":[]}" : yanit;
    }
}
