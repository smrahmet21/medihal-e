package com.medihale;

public enum IhaleDurumu {
    YAKINDA("Yakında"),
    ACIK("Açık"),
    KAPALI("Kapalı");

    public final String etiket;

    IhaleDurumu(String etiket) {
        this.etiket = etiket;
    }
}
