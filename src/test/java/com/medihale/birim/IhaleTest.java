package com.medihale.birim;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.medihale.Ihale;
import com.medihale.IhaleDurumu;
import com.medihale.KuralHatasi;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class IhaleTest {

    private static final LocalDate YAYIN = LocalDate.of(2027, 1, 10);
    private static final LocalDate SON = LocalDate.of(2027, 1, 20);

    static Ihale ihale(String baslik, String kategori, String aciklama, LocalDate yayin, LocalDate son) {
        return new Ihale(0, 1, "Örnek Hastanesi", baslik, kategori, aciklama, yayin, son);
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
    }

    @Test
    void sonTarihYayinTarihindenOnceOlamaz() {
        assertThrows(KuralHatasi.class,
                () -> ihale("Maske Alımı", "Sarf Malzemesi", "Maske alınacaktır.", SON, YAYIN));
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
