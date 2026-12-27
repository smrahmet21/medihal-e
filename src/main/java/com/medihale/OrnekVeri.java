package com.medihale;

import java.time.LocalDate;
import java.util.UUID;

public final class OrnekVeri {

    private OrnekVeri() {
    }

    public static void yukle(KullaniciServisi kullanicilar, UrunDeposu urunler, IhaleServisi ihaleler, LocalDate bugun) {
        if (!kullanicilar.firmalar().isEmpty()) {
            return;
        }
        String sifre = UUID.randomUUID().toString();
        long firma1 = kullanicilar.kaydet(Rol.FIRMA, "Örnek Medikal", "firma1@ornek.test", sifre, "Ankara",
                "Ameliyathane ve cerrahi sarf ürünleri tedarik eden örnek firma.");
        long firma2 = kullanicilar.kaydet(Rol.FIRMA, "Deneme Tıbbi Cihaz", "firma2@ornek.test", sifre, "İzmir",
                "Hasta takip ve ölçüm cihazları satan örnek firma.");
        long kurum = kullanicilar.kaydet(Rol.KURUM, "Örnek Devlet Hastanesi", "kurum@ornek.test", sifre, "Ankara", "");

        urunler.ekle(new Urun(0, firma1, "Pudrasız cerrahi eldiven", "Cerrahi Malzeme", "Steril, 50 çiftlik kutu."));
        urunler.ekle(new Urun(0, firma1, "Üç katlı cerrahi maske", "Sarf Malzemesi", "Lastikli, 50 adetlik kutu."));
        urunler.ekle(new Urun(0, firma2, "Koldan tansiyon aleti", "Tıbbi Cihaz", "Dijital ekranlı, hafızalı model."));

        ihaleler.ekle(new Ihale(0, kurum, "", "Hastane Yatağı Alımı", "Hastane Mobilyası", "Hasta yatağı", 40,
                "Elektrikli, üç motorlu. En az 2 yıl garanti.",
                "Yataklı servisler için 40 adet elektrikli hasta yatağı alınacaktır.",
                bugun.minusDays(30), bugun.minusDays(5)));
        ihaleler.ekle(new Ihale(0, kurum, "", "Biyokimya Kiti Alımı", "Laboratuvar", "Biyokimya kiti", 1200,
                "Teslimde en az 12 ay kullanım süresi kalmış olmalı.",
                "Merkez laboratuvarı için bir yıllık biyokimya kiti alınacaktır.",
                bugun.plusDays(7), bugun.plusDays(28)));
        ihaleler.ekle(new Ihale(0, kurum, "", "Tansiyon Aleti Alımı", "Tıbbi Cihaz", "Tansiyon aleti", 60,
                "Koldan ölçen, dijital ekranlı.",
                "Poliklinikler için 60 adet dijital tansiyon aleti alınacaktır.",
                bugun.minusDays(3), bugun.plusDays(12)));
        ihaleler.ekle(new Ihale(0, kurum, "", "Cerrahi Eldiven Alımı", "Cerrahi Malzeme", "Cerrahi eldiven", 5000,
                "Steril ve pudrasız.",
                "Ameliyathane için 5.000 çift steril cerrahi eldiven alınacaktır.",
                bugun.minusDays(1), bugun.plusDays(20)));
    }
}
