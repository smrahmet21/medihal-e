package com.medihale;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** Geçmiş tekliflerin birim fiyatlarından çıkan öneri: fiyatların %25, %50 ve %75 sırasındaki değerleri. */
public record TeklifAraligi(BigDecimal alt, BigDecimal orta, BigDecimal ust, int teklifSayisi) {

    public static final int EN_AZ_TEKLIF = 5;
    public static final int EN_AZ_FIRMA = 3;

    public record GecmisTeklif(long firmaId, BigDecimal birimFiyat) {
    }

    /** Veri azsa boş döner; yoksa firma, rakibinin fiyatını aralıktan çıkarabilirdi. */
    public static Optional<TeklifAraligi> hesapla(List<GecmisTeklif> gecmis) {
        long firma = gecmis.stream().map(GecmisTeklif::firmaId).distinct().count();
        if (gecmis.size() < EN_AZ_TEKLIF || firma < EN_AZ_FIRMA) {
            return Optional.empty();
        }
        List<BigDecimal> fiyatlar = gecmis.stream().map(GecmisTeklif::birimFiyat).sorted().toList();
        return Optional.of(new TeklifAraligi(siradaki(fiyatlar, 25), siradaki(fiyatlar, 50), siradaki(fiyatlar, 75),
                fiyatlar.size()));
    }

    private static BigDecimal siradaki(List<BigDecimal> sirali, int yuzde) {
        int sira = (sirali.size() * yuzde + 99) / 100;
        return sirali.get(sira - 1);
    }
}
