package com.medihale.ajan;

import java.util.LinkedHashMap;
import java.util.Map;

public record Senaryo(String ad, String baslik, String kategori, String aciklama,
                      String yayinTarihi, String sonTarih, String modelBeklentisi) {

    public Map<String, String> form() {
        Map<String, String> f = new LinkedHashMap<>();
        f.put("baslik", baslik);
        f.put("kategori", kategori);
        f.put("aciklama", aciklama);
        f.put("yayinTarihi", yayinTarihi);
        f.put("sonTarih", sonTarih);
        return f;
    }
}
