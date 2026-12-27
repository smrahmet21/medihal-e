package com.medihale;

import java.math.BigDecimal;
import java.util.UUID;

/** Kimliği rastgeledir: sıra numarası olsaydı firma kaç teklif verildiğini tahmin edebilirdi. */
public record Teklif(UUID id, long ihaleId, long firmaId, String firma, long urunId, String urun,
                     BigDecimal birimFiyat, int teslimGunu, String aciklama, TeklifSonucu sonuc) {

    public static final BigDecimal FIYAT_EN_AZ = new BigDecimal("0.01");
    public static final BigDecimal FIYAT_EN_COK = new BigDecimal("10000000");

    public Teklif {
        aciklama = aciklama == null ? "" : aciklama.strip();
        if (birimFiyat == null || birimFiyat.compareTo(FIYAT_EN_AZ) < 0 || birimFiyat.compareTo(FIYAT_EN_COK) > 0) {
            throw new KuralHatasi("Birim fiyat 0,01 ile 10.000.000 TL arasında olmalı.");
        }
        if (birimFiyat.scale() > 2) {
            throw new KuralHatasi("Birim fiyatta en fazla iki ondalık basamak olabilir. Binlik ayırıcı kullanmayın.");
        }
        if (teslimGunu < 1 || teslimGunu > 365) {
            throw new KuralHatasi("Teslim süresi 1 ile 365 gün arasında olmalı.");
        }
        if (aciklama.length() > 1000) {
            throw new KuralHatasi("Teklif açıklaması en fazla 1000 karakter olabilir.");
        }
    }

    public static BigDecimal fiyat(String metin) {
        String temiz = metin == null ? "" : metin.strip().replace(',', '.');
        if (!temiz.matches("-?\\d{1,12}(\\.\\d{1,6})?")) {
            throw new KuralHatasi("Birim fiyatı 48,50 biçiminde yazın.");
        }
        return new BigDecimal(temiz);
    }

    public BigDecimal toplam(int miktar) {
        return birimFiyat.multiply(BigDecimal.valueOf(miktar));
    }
}
