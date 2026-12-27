package com.medihale.ajan;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.LinkedHashMap;
import java.util.Map;

public record Senaryo(String ad, String gereksinim, String neden, String baslik, String kategori, String istenenUrun,
                      String miktar, String aciklama, String yayinTarihi, String sonTarih, String modelBeklentisi) {

    /** Modelin yazmadığı form alanları örnek ihaleden gelir. Boş yazdığı alan boş kalır. */
    static Senaryo oku(JsonNode n, Map<String, String> ornek) {
        Map<String, String> f = new LinkedHashMap<>(ornek);
        f.replaceAll((ad, deger) -> n.has(ad) ? alan(n, ad) : deger);
        return new Senaryo(alan(n, "ad"), alan(n, "gereksinim"), alan(n, "neden"), f.get("baslik"), f.get("kategori"),
                f.get("istenenUrun"), f.get("miktar"), f.get("aciklama"), f.get("yayinTarihi"), f.get("sonTarih"),
                alan(n, "beklenen"));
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
