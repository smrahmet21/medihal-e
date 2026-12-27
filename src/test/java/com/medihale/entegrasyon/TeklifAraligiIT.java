package com.medihale.entegrasyon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medihale.BildirimServisi;
import com.medihale.Ihale;
import com.medihale.IhaleServisi;
import com.medihale.JdbcIhaleDeposu;
import com.medihale.Kullanici;
import com.medihale.KullaniciServisi;
import com.medihale.Rol;
import com.medihale.TeklifAraligi;
import com.medihale.TeklifServisi;
import com.medihale.Urun;
import com.medihale.UrunDeposu;
import com.medihale.Veritabani;
import com.medihale.ajan.IlerleyenSaat;
import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TeklifAraligiIT {

    private static final String ELDIVEN = "Cerrahi eldiven";
    private static final String ONLUK = "Ameliyat önlüğü";

    private final IlerleyenSaat saat = new IlerleyenSaat();
    private final List<Kullanici> firmalar = new ArrayList<>();
    private Veritabani vt;
    private KullaniciServisi kullanicilar;
    private UrunDeposu urunler;
    private IhaleServisi ihaleler;
    private TeklifServisi teklifler;
    private Kullanici kurum;

    @BeforeEach
    void hazirla() {
        vt = new Veritabani("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        kullanicilar = new KullaniciServisi(vt);
        urunler = new UrunDeposu(vt);
        BildirimServisi bildirimler = new BildirimServisi(vt);
        ihaleler = new IhaleServisi(new JdbcIhaleDeposu(vt), bildirimler::yeniIhale);
        teklifler = new TeklifServisi(vt, ihaleler, urunler, bildirimler, saat);
        kurum = uye(Rol.KURUM);
        for (int i = 0; i < 5; i++) {
            Kullanici firma = uye(Rol.FIRMA);
            urunler.ekle(new Urun(0, firma.id(), "Ürün", "Cerrahi Malzeme", "Test ürünü"));
            firmalar.add(firma);
        }
    }

    @AfterEach
    void kapat() {
        vt.close();
    }

    private Kullanici uye(Rol rol) {
        return kullanicilar.bul(kullanicilar.kaydet(rol, "Test " + rol, UUID.randomUUID() + "@test.test", "sifre-12345",
                "Ankara", "")).orElseThrow();
    }

    /** Bugün açılıp bugün biten bir ihaleye her fiyat için sıradaki firma teklif verir. */
    private Ihale ihale(String urun, String... fiyatlar) {
        Ihale ihale = ihaleler.bul(ihaleler.ekle(new Ihale(0, kurum.id(), "", "Test Alımı", "Cerrahi Malzeme", urun,
                100, "", "Test açıklaması yeterince uzun.", saat.bugun(), saat.bugun()))).orElseThrow();
        for (int i = 0; i < fiyatlar.length; i++) {
            long urunId = teklifler.uygunUrunler(firmalar.get(i), ihale).get(0).id();
            teklifler.ver(firmalar.get(i), ihale, urunId, new BigDecimal(fiyatlar[i]), 10, "");
        }
        return ihale;
    }

    private Optional<TeklifAraligi> aralik(Ihale ihale) {
        return teklifler.onerilenAralik(firmalar.get(0), ihale);
    }

    @Test
    void kapananIhalelerinTekliflerindenHesaplanir() {
        ihale(ELDIVEN, "42", "48", "55");
        ihale(ELDIVEN, "50", "45", "60");
        saat.ilerlet(1);

        TeklifAraligi a = aralik(ihale(ELDIVEN)).orElseThrow();

        assertEquals(List.of(new BigDecimal("45.00"), new BigDecimal("48.00"), new BigDecimal("55.00")),
                List.of(a.alt(), a.orta(), a.ust()));
        assertEquals(6, a.teklifSayisi());
    }

    @Test
    void acikIhaleyeVerilenTeklifAraligiDegistirmez() {
        ihale(ELDIVEN, "40", "42", "45", "48", "50");
        saat.ilerlet(1);
        Ihale acik = ihale(ELDIVEN);
        TeklifAraligi once = aralik(acik).orElseThrow();

        ihale(ELDIVEN, "1", "2", "3", "4", "5");
        assertEquals(once, aralik(acik).orElseThrow());

        saat.ilerlet(1);
        assertEquals(10, aralik(ihale(ELDIVEN)).orElseThrow().teklifSayisi());
    }

    @Test
    void yalnizcaAcikIhalelerdeTeklifVarsaAralikYok() {
        Ihale acik = ihale(ELDIVEN, "40", "42", "45", "48", "50");

        assertTrue(aralik(acik).isEmpty());
    }

    @Test
    void baskaUrununTeklifleriHesabaGirmez() {
        ihale(ONLUK, "40", "42", "45", "48", "50");
        saat.ilerlet(1);

        assertTrue(aralik(ihale(ELDIVEN)).isEmpty());
        assertTrue(aralik(ihale(ONLUK)).isPresent());
    }

    @Test
    void onIkiAydanEskiIhalelerHesabaGirmez() {
        ihale(ELDIVEN, "40", "42", "45", "48", "50");
        int yil = (int) ChronoUnit.DAYS.between(saat.bugun(), saat.bugun().plusMonths(12));

        saat.ilerlet(yil);
        assertTrue(aralik(ihale(ELDIVEN)).isPresent(), "tam 12 ay önce kapanan sayılır");
        saat.ilerlet(1);
        assertTrue(aralik(ihale(ELDIVEN)).isEmpty(), "12 aydan eski sayılmaz");
    }

    @Test
    void urunuOlmayanFirmaVeKurumAraligiGoremez() {
        ihale(ELDIVEN, "40", "42", "45", "48", "50");
        saat.ilerlet(1);
        Ihale acik = ihale(ELDIVEN);

        assertTrue(aralik(acik).isPresent());
        assertTrue(teklifler.onerilenAralik(uye(Rol.FIRMA), acik).isEmpty());
        assertTrue(teklifler.onerilenAralik(kurum, acik).isEmpty());
    }
}
