package com.medihale.ajan;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Sırayla hazır yanıt verir. Yanıtları bitince boş senaryo listesi döndürür. */
class SahteModel extends DilModeli {

    final Deque<String> ihaleYanitlari = new ArrayDeque<>();
    final Deque<String> teklifYanitlari = new ArrayDeque<>();
    final List<String> ihaleIstekleri = new ArrayList<>();
    final List<String> yorumIstekleri = new ArrayList<>();

    SahteModel() {
        super("http://localhost:1", "sahte-model", "");
    }

    @Override
    public String sor(String gorev, String girdi, boolean jsonIste) {
        if (!jsonIste) {
            yorumIstekleri.add(girdi);
            return "Modelin yorumu";
        }
        boolean teklif = gorev.contains("kapalı teklif");
        if (!teklif) {
            ihaleIstekleri.add(girdi);
        }
        String yanit = (teklif ? teklifYanitlari : ihaleYanitlari).poll();
        return yanit == null ? "{\"senaryolar\":[]}" : yanit;
    }
}
