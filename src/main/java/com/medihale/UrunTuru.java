package com.medihale;

import java.util.List;
import java.util.Optional;

public record UrunTuru(String kategori, String ad, String birim) {

    public static final List<UrunTuru> LISTE = List.of(
            new UrunTuru("Cerrahi Malzeme", "Cerrahi eldiven", "çift"),
            new UrunTuru("Cerrahi Malzeme", "Ameliyat önlüğü", "adet"),
            new UrunTuru("Cerrahi Malzeme", "Dikiş ipliği", "kutu"),
            new UrunTuru("Tıbbi Cihaz", "Tansiyon aleti", "adet"),
            new UrunTuru("Tıbbi Cihaz", "Hasta monitörü", "adet"),
            new UrunTuru("Tıbbi Cihaz", "Ateş ölçer", "adet"),
            new UrunTuru("Laboratuvar", "Biyokimya kiti", "kutu"),
            new UrunTuru("Laboratuvar", "Santrifüj cihazı", "adet"),
            new UrunTuru("Laboratuvar", "Kan alma tüpü", "kutu"),
            new UrunTuru("İlaç", "Ağrı kesici", "kutu"),
            new UrunTuru("İlaç", "Serum fizyolojik", "şişe"),
            new UrunTuru("İlaç", "Antibiyotik", "kutu"),
            new UrunTuru("Sarf Malzemesi", "Cerrahi maske", "kutu"),
            new UrunTuru("Sarf Malzemesi", "Serum seti", "adet"),
            new UrunTuru("Sarf Malzemesi", "Enjektör", "kutu"),
            new UrunTuru("Hastane Mobilyası", "Hasta yatağı", "adet"),
            new UrunTuru("Hastane Mobilyası", "Sedye", "adet"),
            new UrunTuru("Hastane Mobilyası", "Tekerlekli sandalye", "adet"));

    public static Optional<UrunTuru> bul(String kategori, String ad) {
        return LISTE.stream().filter(u -> u.kategori().equals(kategori) && u.ad().equals(ad)).findFirst();
    }
}
