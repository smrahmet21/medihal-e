package com.medihale;

public enum TeklifSonucu {
    BEKLIYOR("Sonuç bekleniyor"),
    KAZANDI("Kazandı"),
    KAYBETTI("Kazanamadı");

    public final String etiket;

    TeklifSonucu(String etiket) {
        this.etiket = etiket;
    }
}
