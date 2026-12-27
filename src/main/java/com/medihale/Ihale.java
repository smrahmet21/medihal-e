package com.medihale;

import java.time.LocalDate;
import java.util.List;

public record Ihale(long id, long kurumId, String kurum, String baslik, String kategori, String istenenUrun,
                    int miktar, String sartlar, String aciklama, LocalDate yayinTarihi, LocalDate sonTarih) {

    public static final List<String> KATEGORILER = List.of(
            "Cerrahi Malzeme", "Tıbbi Cihaz", "Laboratuvar", "İlaç", "Sarf Malzemesi", "Hastane Mobilyası");

    public static final int BASLIK_EN_AZ = 3;
    public static final int BASLIK_EN_COK = 150;
    public static final int ACIKLAMA_EN_AZ = 10;
    public static final int ACIKLAMA_EN_COK = 2000;
    public static final int SARTLAR_EN_COK = 1000;
    public static final int MIKTAR_EN_COK = 1_000_000;

    public Ihale {
        baslik = baslik == null ? "" : baslik.strip();
        aciklama = aciklama == null ? "" : aciklama.strip();
        sartlar = sartlar == null ? "" : sartlar.strip();
        if (baslik.length() < BASLIK_EN_AZ || baslik.length() > BASLIK_EN_COK) {
            throw new KuralHatasi("Başlık 3 ile 150 karakter arasında olmalı.");
        }
        if (aciklama.length() < ACIKLAMA_EN_AZ || aciklama.length() > ACIKLAMA_EN_COK) {
            throw new KuralHatasi("Açıklama 10 ile 2000 karakter arasında olmalı.");
        }
        if (kategori == null || !KATEGORILER.contains(kategori)) {
            throw new KuralHatasi("Listeden bir kategori seçin.");
        }
        if (UrunTuru.bul(kategori, istenenUrun).isEmpty()) {
            throw new KuralHatasi("İstenen ürün, seçilen kategorinin ürünlerinden biri olmalı.");
        }
        if (miktar < 1 || miktar > MIKTAR_EN_COK) {
            throw new KuralHatasi("Miktar 1 ile 1.000.000 arasında tam sayı olmalı.");
        }
        if (sartlar.length() > SARTLAR_EN_COK) {
            throw new KuralHatasi("Teknik şartlar en fazla 1000 karakter olabilir.");
        }
        if (yayinTarihi == null || sonTarih == null) {
            throw new KuralHatasi("Yayın tarihi ve son tarih zorunlu.");
        }
        if (sonTarih.isBefore(yayinTarihi)) {
            throw new KuralHatasi("Son tarih, yayın tarihinden önce olamaz.");
        }
    }

    public String birim() {
        return UrunTuru.bul(kategori, istenenUrun).orElseThrow().birim();
    }

    public IhaleDurumu durum(LocalDate bugun) {
        if (bugun.isBefore(yayinTarihi)) {
            return IhaleDurumu.YAKINDA;
        }
        if (bugun.isAfter(sonTarih)) {
            return IhaleDurumu.KAPALI;
        }
        return IhaleDurumu.ACIK;
    }
}
