package com.medihale;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

public final class OrnekVeri {

    private OrnekVeri() {
    }

    /** Geçmiş ihaleler, sitede ilk açılıştan itibaren teklif aralığı görünsün diye eklenir. */
    public static void yukle(KullaniciServisi kullanicilar, UrunDeposu urunler, IhaleServisi ihaleler,
                             Function<LocalDate, TeklifServisi> gundekiTeklifler, LocalDate bugun) {
        if (!kullanicilar.firmalar().isEmpty()) {
            return;
        }
        String sifre = UUID.randomUUID().toString();
        long firma1 = kullanicilar.kaydet(Rol.FIRMA, "Örnek Medikal", "firma1@ornek.test", sifre, "Ankara",
                "Ameliyathane ve cerrahi sarf ürünleri tedarik eden örnek firma.");
        long firma2 = kullanicilar.kaydet(Rol.FIRMA, "Deneme Tıbbi Cihaz", "firma2@ornek.test", sifre, "İzmir",
                "Hasta takip ve ölçüm cihazları satan örnek firma.");
        long firma3 = kullanicilar.kaydet(Rol.FIRMA, "Numune Sağlık Ürünleri", "firma3@ornek.test", sifre, "Bursa",
                "Hastanelere sarf malzemesi ve küçük cihaz satan örnek firma.");
        long kurum = kullanicilar.kaydet(Rol.KURUM, "Örnek Devlet Hastanesi", "kurum@ornek.test", sifre, "Ankara", "");

        urunler.ekle(new Urun(0, firma1, "Pudrasız cerrahi eldiven", "Cerrahi Malzeme", "Steril, 50 çiftlik kutu."));
        urunler.ekle(new Urun(0, firma1, "Üç katlı cerrahi maske", "Sarf Malzemesi", "Lastikli, 50 adetlik kutu."));
        urunler.ekle(new Urun(0, firma1, "Masa tipi tansiyon aleti", "Tıbbi Cihaz", "Poliklinik kullanımı için."));
        urunler.ekle(new Urun(0, firma2, "Koldan tansiyon aleti", "Tıbbi Cihaz", "Dijital ekranlı, hafızalı model."));
        urunler.ekle(new Urun(0, firma2, "Steril muayene eldiveni", "Cerrahi Malzeme", "Tek kullanımlık, çift paketli."));
        urunler.ekle(new Urun(0, firma3, "Lateks cerrahi eldiven", "Cerrahi Malzeme", "Steril, farklı bedenlerde."));
        urunler.ekle(new Urun(0, firma3, "Taşınabilir tansiyon aleti", "Tıbbi Cihaz", "Şarjlı, çantalı model."));

        List<Long> firmalar = List.of(firma1, firma2, firma3);
        Gecmis gecmis = new Gecmis(kullanicilar, urunler, ihaleler, gundekiTeklifler, kurum, firmalar);
        gecmis.ekle("Ameliyathane Eldiven Alımı", "Cerrahi Malzeme", "Cerrahi eldiven", 3000,
                bugun.minusDays(150), "42", "48", "55");
        gecmis.ekle("Yıllık Eldiven Alımı", "Cerrahi Malzeme", "Cerrahi eldiven", 12000,
                bugun.minusDays(45), "50", "45", "60");
        gecmis.ekle("Servisler İçin Tansiyon Aleti", "Tıbbi Cihaz", "Tansiyon aleti", 25,
                bugun.minusDays(120), "1150", "1290", "1420");
        gecmis.ekle("Acil Servis Tansiyon Aleti", "Tıbbi Cihaz", "Tansiyon aleti", 40,
                bugun.minusDays(60), "1350", "1200", "1600");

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

    private record Gecmis(KullaniciServisi kullanicilar, UrunDeposu urunler, IhaleServisi ihaleler,
                          Function<LocalDate, TeklifServisi> gundekiTeklifler, long kurum, List<Long> firmalar) {

        /** Kapanmış bir ihale ekler: her firma sırayla bir teklif verir, en ucuz teklif kazanır. */
        void ekle(String baslik, String kategori, String urun, int miktar, LocalDate son, String... fiyatlar) {
            long id = ihaleler.ekle(new Ihale(0, kurum, "", baslik, kategori, urun, miktar, "",
                    "Geçmiş dönem için eklenmiş örnek ihale.", son.minusDays(20), son));
            Ihale ihale = ihaleler.bul(id).orElseThrow();
            for (int i = 0; i < fiyatlar.length; i++) {
                Kullanici firma = kullanicilar.bul(firmalar.get(i)).orElseThrow();
                TeklifServisi teklifler = gundekiTeklifler.apply(son);
                teklifler.ver(firma, ihale, teklifler.uygunUrunler(firma, ihale).get(0).id(),
                        new BigDecimal(fiyatlar[i]), 15 + 5 * i, "");
            }
            TeklifServisi kapaninca = gundekiTeklifler.apply(son.plusDays(1));
            Kullanici sahibi = kullanicilar.bul(kurum).orElseThrow();
            kapaninca.kazananSec(sahibi, ihale, kapaninca.gelenTeklifler(sahibi, ihale).get(0).id().toString());
        }
    }
}
