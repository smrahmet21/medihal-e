package com.medihale;

import java.util.List;
import java.util.Locale;

/**
 * Sayfalardaki fotoğraflar. Her ürün türünün, adından türetilen bir fotoğrafı vardır: "Cerrahi eldiven" için
 * /gorsel/cerrahi-eldiven.jpg. Kaynakları belgeler/gorsel-kaynaklari.md dosyasında yazar.
 */
final class Gorsel {

    private static final Locale TURKCE = Locale.forLanguageTag("tr");

    private Gorsel() {
    }

    /** Adında bir ürün türü geçiyorsa onun, geçmiyorsa kategorideki ilk türün fotoğrafını verir. */
    static String urun(String kategori, String ad) {
        List<UrunTuru> turler = UrunTuru.LISTE.stream().filter(t -> t.kategori().equals(kategori)).toList();
        UrunTuru secilen = turler.stream()
                .filter(t -> ad.toLowerCase(TURKCE).contains(t.ad().toLowerCase(TURKCE))).findFirst().orElse(turler.get(0));
        return "/gorsel/" + kisaAd(secilen.ad()) + ".jpg";
    }

    static String kategori(String kategori) {
        return urun(kategori, "");
    }

    /** Dosya adı ve CSS sınıfı için: "Tıbbi Cihaz" yerine "tibbi-cihaz". */
    static String kisaAd(String ad) {
        return ad.toLowerCase(TURKCE).replace('ç', 'c').replace('ğ', 'g').replace('ı', 'i').replace('ö', 'o')
                .replace('ş', 's').replace('ü', 'u').replace(' ', '-');
    }
}
