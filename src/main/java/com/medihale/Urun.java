package com.medihale;

public record Urun(long id, long firmaId, String ad, String kategori, String aciklama) {

    public Urun {
        ad = ad == null ? "" : ad.strip();
        aciklama = aciklama == null ? "" : aciklama.strip();
        if (ad.length() < 2 || ad.length() > 120) {
            throw new KuralHatasi("Ürün adı 2 ile 120 karakter arasında olmalı.");
        }
        if (aciklama.isEmpty() || aciklama.length() > 500) {
            throw new KuralHatasi("Ürün açıklaması 1 ile 500 karakter arasında olmalı.");
        }
        if (kategori == null || !Ihale.KATEGORILER.contains(kategori)) {
            throw new KuralHatasi("Listeden bir kategori seçin.");
        }
    }
}
