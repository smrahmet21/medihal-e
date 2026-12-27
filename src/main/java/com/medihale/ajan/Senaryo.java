package com.medihale.ajan;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.LinkedHashMap;
import java.util.Map;

public record Senaryo(String ad, String gereksinim, String neden, String baslik, String kategori, String istenenUrun,
                      String miktar, String aciklama, String yayinTarihi, String sonTarih, String modelBeklentisi) {

    static Senaryo oku(JsonNode n) {
        return new Senaryo(alan(n, "ad"), alan(n, "gereksinim"), alan(n, "neden"), alan(n, "baslik"),
                alan(n, "kategori"), alan(n, "istenenUrun"), alan(n, "miktar"), alan(n, "aciklama"),
                alan(n, "yayinTarihi"), alan(n, "sonTarih"), alan(n, "beklenen"));
    }

    static String alan(JsonNode n, String ad) {
        return n.path(ad).asText("");
    }

    public Map<String, String> form() {
        Map<String, String> f = new LinkedHashMap<>();
        f.put("baslik", baslik);
        f.put("kategori", kategori);
        f.put("istenenUrun", istenenUrun);
        f.put("miktar", miktar);
        f.put("aciklama", aciklama);
        f.put("yayinTarihi", yayinTarihi);
        f.put("sonTarih", sonTarih);
        return f;
    }
}
