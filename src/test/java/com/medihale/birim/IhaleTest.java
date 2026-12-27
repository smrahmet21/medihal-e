package com.medihale.birim;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.medihale.Ihale;
import com.medihale.IhaleDurumu;
import com.medihale.KuralHatasi;
import com.medihale.UrunTuru;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class IhaleTest {

    private static final LocalDate YAYIN = LocalDate.of(2027, 1, 10);
    private static final LocalDate SON = LocalDate.of(2027, 1, 20);

    static Ihale ihale(String baslik, String kategori, String aciklama, LocalDate yayin, LocalDate son) {
        String urun = UrunTuru.LISTE.stream().filter(u -> u.kategori().equals(kategori)).map(UrunTuru::ad)
                .findFirst().orElse("Cerrahi eldiven");
        return new Ihale(0, 1, "Örnek Hastanesi", baslik, kategori, urun, 10, "", aciklama, yayin, son);
    }

    private static Ihale istekle(String urun, int miktar, String sartlar) {
        return new Ihale(0, 1, "Örnek Hastanesi", "Eldiven Alımı", "Cerrahi Malzeme", urun, miktar, sartlar,
                "Steril eldiven alınacaktır.", YAYIN, SON);
    }

    private static Ihale gecerli() {
        return ihale("Cerrahi Eldiven Alımı", "Cerrahi Malzeme", "Steril eldiven alınacaktır.", YAYIN, SON);
    }

    @Test
    void yayinTarihindenOnceYakindaGorunur() {
        assertEquals(IhaleDurumu.YAKINDA, gecerli().durum(YAYIN.minusDays(1)));
    }

    @Test
    void yayinGunundeAcikGorunur() {
        assertEquals(IhaleDurumu.ACIK, gecerli().durum(YAYIN));
    }

    @Test
    void sonGundeHalaAcikGorunur() {
        assertEquals(IhaleDurumu.ACIK, gecerli().durum(SON));
    }

    @Test
    void sonGundenSonraKapaliGorunur() {
        assertEquals(IhaleDurumu.KAPALI, gecerli().durum(SON.plusDays(1)));
    }

    @Test
    void baslikUzunlukSinirlariUygulanir() {
        assertThrows(KuralHatasi.class, () -> baslikla("ab"));
        assertDoesNotThrow(() -> baslikla("abc"));
        assertDoesNotThrow(() -> baslikla("a".repeat(150)));
        assertThrows(KuralHatasi.class, () -> baslikla("a".repeat(151)));
    }

    @Test
    void yalnizcaBosluktanOlusanBaslikKabulEdilmez() {
        assertThrows(KuralHatasi.class, () -> baslikla("      "));
    }

    @Test
    void aciklamaUzunlukSinirlariUygulanir() {
        assertThrows(KuralHatasi.class, () -> aciklamayla("a".repeat(9)));
        assertDoesNotThrow(() -> aciklamayla("a".repeat(10)));
        assertDoesNotThrow(() -> aciklamayla("a".repeat(2000)));
        assertThrows(KuralHatasi.class, () -> aciklamayla("a".repeat(2001)));
    }

    @Test
    void listedeOlmayanKategoriKabulEdilmez() {
        assertThrows(KuralHatasi.class, () -> ihale("Maske Alımı", "Gıda", "Maske alınacaktır.", YAYIN, SON));
        assertThrows(KuralHatasi.class, () -> ihale("Maske Alımı", null, "Maske alınacaktır.", YAYIN, SON));
    }

    @Test
    void miktarSinirlariUygulanir() {
        assertThrows(KuralHatasi.class, () -> istekle("Cerrahi eldiven", 0, ""));
        assertDoesNotThrow(() -> istekle("Cerrahi eldiven", 1, ""));
        assertDoesNotThrow(() -> istekle("Cerrahi eldiven", 1_000_000, ""));
        assertThrows(KuralHatasi.class, () -> istekle("Cerrahi eldiven", 1_000_001, ""));
    }

    @Test
    void istenenUrunSecilenKategoridenOlmali() {
        assertEquals("çift", istekle("Cerrahi eldiven", 5, "").birim());
        assertThrows(KuralHatasi.class, () -> istekle("Hasta yatağı", 5, ""));
        assertThrows(KuralHatasi.class, () -> istekle("Olmayan ürün", 5, ""));
        assertThrows(KuralHatasi.class, () -> istekle(null, 5, ""));
    }

    @Test
    void teknikSartlarBinKarakteriGecemez() {
        assertDoesNotThrow(() -> istekle("Cerrahi eldiven", 5, "a".repeat(1000)));
        assertThrows(KuralHatasi.class, () -> istekle("Cerrahi eldiven", 5, "a".repeat(1001)));
    }

    @Test
    void sonTarihYayinTarihindenOnceOlamaz() {
        assertThrows(KuralHatasi.class,
                () -> ihale("Maske Alımı", "Sarf Malzemesi", "Maske alınacaktır.", SON, YAYIN));
    }

    @Test
    void yayinVeSonTarihZorunlu() {
        assertThrows(KuralHatasi.class, () -> ihale("Maske Alımı", "Sarf Malzemesi", "Maske alınacaktır.", null, SON));
        assertThrows(KuralHatasi.class, () -> ihale("Maske Alımı", "Sarf Malzemesi", "Maske alınacaktır.", YAYIN, null));
    }

    @Test
    void ayniGunBaslayipBitenIhaleKabulEdilir() {
        assertDoesNotThrow(() -> ihale("Maske Alımı", "Sarf Malzemesi", "Maske alınacaktır.", YAYIN, YAYIN));
    }

    private static Ihale baslikla(String baslik) {
        return ihale(baslik, "Cerrahi Malzeme", "Steril eldiven alınacaktır.", YAYIN, SON);
    }

    private static Ihale aciklamayla(String aciklama) {
        return ihale("Maske Alımı", "Cerrahi Malzeme", aciklama, YAYIN, SON);
    }
}
