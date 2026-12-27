package com.medihale.entegrasyon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medihale.BildirimServisi;
import com.medihale.Ihale;
import com.medihale.IhaleServisi;
import com.medihale.JdbcIhaleDeposu;
import com.medihale.KullaniciServisi;
import com.medihale.KuralHatasi;
import com.medihale.Rol;
import com.medihale.Urun;
import com.medihale.UrunDeposu;
import com.medihale.UrunTuru;
import com.medihale.Veritabani;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class VeritabaniIT {

    private static final LocalDate BUGUN = LocalDate.now();

    private Veritabani vt;
    private KullaniciServisi kullanicilar;
    private BildirimServisi bildirimler;
    private UrunDeposu urunler;
    private IhaleServisi ihaleler;
    private long kurum;
    private long firma;

    @BeforeEach
    void hazirla() {
        vt = new Veritabani("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        kullanicilar = new KullaniciServisi(vt);
        bildirimler = new BildirimServisi(vt);
        urunler = new UrunDeposu(vt);
        ihaleler = new IhaleServisi(new JdbcIhaleDeposu(vt), bildirimler::yeniIhale);
        kurum = kullanicilar.kaydet(Rol.KURUM, "Test Hastanesi", "kurum@test.test", "sifre-12345", "Ankara", "");
        firma = kullanicilar.kaydet(Rol.FIRMA, "Test Medikal", "firma@test.test", "sifre-12345", "İzmir", "Tanıtım");
    }

    @AfterEach
    void kapat() {
        vt.close();
    }

    private Ihale ihale(String baslik, String kategori) {
        String urun = UrunTuru.LISTE.stream().filter(u -> u.kategori().equals(kategori)).findFirst().orElseThrow().ad();
        return new Ihale(0, kurum, "", baslik, kategori, urun, 25, "Steril olmalı.", "Test açıklaması yeterince uzun.",
                BUGUN, BUGUN.plusDays(5));
    }

    @Test
    void eklenenIhaleVeritabanindanAyniBilgilerleOkunur() {
        long id = ihaleler.ekle(ihale("İğne Ucu Alımı", "Sarf Malzemesi"));
        Ihale okunan = ihaleler.bul(id).orElseThrow();

        assertEquals("İğne Ucu Alımı", okunan.baslik());
        assertEquals("Test Hastanesi", okunan.kurum());
        assertEquals("Cerrahi maske", okunan.istenenUrun());
        assertEquals(25, okunan.miktar());
        assertEquals("Steril olmalı.", okunan.sartlar());
        assertEquals(BUGUN.plusDays(5), okunan.sonTarih());
    }

    @Test
    void sqlEnjeksiyonuDenemesiDuzMetinOlarakSaklanir() {
        String baslik = "x'); DROP TABLE ihale; --";
        long id = ihaleler.ekle(ihale(baslik, "Laboratuvar"));

        assertEquals(baslik, ihaleler.bul(id).orElseThrow().baslik());
        assertEquals(1, ihaleler.ara("", "", null, BUGUN).size());
    }

    @Test
    void ayniEpostaIkinciKezKaydedilemez() {
        assertThrows(KuralHatasi.class, () -> kullanicilar.kaydet(Rol.FIRMA, "Başka", "FIRMA@test.test",
                "sifre-12345", "Bursa", ""));
    }

    @Test
    void girisYalnizcaDogruSifreyleYapilir() {
        assertTrue(kullanicilar.girisYap("firma@test.test", "sifre-12345").isPresent());
        assertTrue(kullanicilar.girisYap("firma@test.test", "yanlis-sifre").isEmpty());
        assertTrue(kullanicilar.girisYap("yok@test.test", "sifre-12345").isEmpty());
    }

    @Test
    void firmaYalnizcaUrunuOlanKategorideBildirimAlir() {
        urunler.ekle(new Urun(0, firma, "Tansiyon aleti", "Tıbbi Cihaz", "Dijital"));
        urunler.ekle(new Urun(0, firma, "Ateş ölçer", "Tıbbi Cihaz", "Temassız"));

        ihaleler.ekle(ihale("Monitör Alımı", "Tıbbi Cihaz"));
        ihaleler.ekle(ihale("Yatak Alımı", "Hastane Mobilyası"));

        assertEquals(1, bildirimler.listele(firma).size());
        assertEquals("Tıbbi Cihaz alanında yeni ihale: Monitör Alımı", bildirimler.listele(firma).get(0).metin());
    }

    @Test
    void okunanBildirimlerSayactanDuser() {
        urunler.ekle(new Urun(0, firma, "Tansiyon aleti", "Tıbbi Cihaz", "Dijital"));
        ihaleler.ekle(ihale("Monitör Alımı", "Tıbbi Cihaz"));
        assertEquals(1, bildirimler.okunmamisSayisi(firma));

        bildirimler.hepsiniOkunduYap(firma);

        assertEquals(0, bildirimler.okunmamisSayisi(firma));
    }
}
