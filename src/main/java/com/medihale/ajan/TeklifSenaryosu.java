package com.medihale.ajan;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;

/** Birden çok hesabın sırayla yaptığı işlemler. */
record TeklifSenaryosu(String ad, String gereksinim, String neden, List<Adim> adimlar) {

    record Adim(String kim, String islem, String birimFiyat, String kimin, int gun) {

        @Override
        public String toString() {
            String ek = switch (islem) {
                case "teklif_ver", "teklif_degistir" -> " " + birimFiyat + " TL";
                case "teklif_oku", "kazanan_sec" -> " (" + kimin + ")";
                case "gun_ilerlet" -> " " + gun;
                default -> "";
            };
            return (islem.equals("gun_ilerlet") ? "" : kim + ": ") + islem + ek;
        }
    }

    static TeklifSenaryosu oku(JsonNode n) {
        List<Adim> adimlar = new ArrayList<>();
        for (JsonNode a : n.path("adimlar")) {
            adimlar.add(new Adim(Senaryo.alan(a, "kim"), Senaryo.alan(a, "islem"), Senaryo.alan(a, "birimFiyat"),
                    Senaryo.alan(a, "kimin"), a.path("gun").asInt(0)));
        }
        return new TeklifSenaryosu(Senaryo.alan(n, "ad"), Senaryo.alan(n, "gereksinim"), Senaryo.alan(n, "neden"), adimlar);
    }
}
