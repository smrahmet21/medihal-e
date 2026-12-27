package com.medihale.ajan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medihale.ajan.TeklifSenaryosu.Adim;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TeklifHakemiTest {

    private final TeklifHakemi hakem = new TeklifHakemi();

    private String teklif(String kim, String fiyat) {
        return hakem.beklenen(new Adim(kim, "teklif_ver", fiyat, "", 0));
    }

    private String islem(String kim, String islem, String kimin) {
        return hakem.beklenen(new Adim(kim, islem, "", kimin, 0));
    }

    private void gunGecsin(int gun) {
        hakem.beklenen(new Adim("", "gun_ilerlet", "", "", gun));
    }

    @Test
    void firmaKendiTeklifiniHerZamanGorur() {
        teklif("firmaA", "50");
        assertEquals("GORUNUR", islem("firmaA", "teklif_oku", "firmaA"));
        gunGecsin(6);
        assertTrue(hakem.gorebilir("firmaA", "firmaA"));
        assertEquals(Set.of(), hakem.denenen());
    }

    @Test
    void rakipFirmaHicbirZamanGoremez() {
        teklif("firmaA", "50");
        assertEquals("YOK", islem("firmaB", "teklif_oku", "firmaA"));
        gunGecsin(6);
        assertFalse(hakem.gorebilir("firmaB", "firmaA"));
        assertEquals(Set.of("G14"), hakem.denenen());
    }

    @Test
    void kurumYalnizcaKapandiktanSonraGorur() {
        teklif("firmaA", "50");
        gunGecsin(5);
        assertEquals("YOK", islem("kurum", "teklif_oku", "firmaA"));
        gunGecsin(1);
        assertEquals("GORUNUR", islem("kurum", "teklif_oku", "firmaA"));
        assertEquals("YOK", islem("baskaKurum", "teklif_oku", "firmaA"));
        assertEquals("GIRIS", islem("ziyaretci", "teklif_oku", "firmaA"));
        assertEquals(Set.of("G15"), hakem.denenen());
    }

    @Test
    void teklifiYalnizcaUygunFirmaAcikIhaledeVerir() {
        assertEquals("KABUL", teklif("firmaA", "0.01"));
        assertEquals("KABUL", teklif("firmaB", "10000000"));
        assertEquals("RED", teklif("urunsuzFirma", "50"));
        assertEquals("YASAK", teklif("kurum", "50"));
        assertEquals("GIRIS", teklif("ziyaretci", "50"));
        gunGecsin(6);
        assertEquals("RED", teklif("firmaA", "50"));
        assertEquals(Set.of("G10", "G11"), hakem.denenen());
    }

    @Test
    void fiyatKuraliUygulanir() {
        for (String fiyat : new String[] {"0", "-5", "10000000.01", "48.505", "elli", ""}) {
            assertEquals("RED", teklif("firmaA", fiyat), fiyat);
        }
        assertEquals(Set.of("G12"), hakem.denenen());
        assertEquals("KABUL", teklif("firmaA", "48,50"));
    }

    @Test
    void ikiKuraliBirdenBozanAdimHicbiriniDenemisSayilmaz() {
        assertEquals("RED", teklif("urunsuzFirma", "0"));
        assertEquals(Set.of(), hakem.denenen());
    }

    @Test
    void ikinciTeklifEskisininYerineGecer() {
        teklif("firmaA", "50");
        assertEquals("KABUL", teklif("firmaA", "45"));
        assertEquals(Set.of("firmaA"), hakem.teklifVerenler());
        assertEquals(Set.of("G13"), hakem.denenen());
        assertEquals("KABUL", islem("firmaA", "teklif_geri_cek", ""));
        assertEquals("RED", islem("firmaA", "teklif_geri_cek", ""));
    }

    @Test
    void kazananKapandiktanSonraBirKezSecilir() {
        teklif("firmaA", "50");
        teklif("firmaB", "45");
        assertEquals("RED", islem("kurum", "kazanan_sec", "firmaA"));
        gunGecsin(6);
        assertEquals("RED", islem("baskaKurum", "kazanan_sec", "firmaA"));
        assertEquals("YASAK", islem("firmaA", "kazanan_sec", "firmaA"));
        assertEquals("KABUL", islem("kurum", "kazanan_sec", "firmaB"));
        assertEquals("RED", islem("kurum", "kazanan_sec", "firmaA"));
        assertEquals("firmaB", hakem.kazanan());
        assertEquals(Set.of("G16"), hakem.denenen());
    }
}
