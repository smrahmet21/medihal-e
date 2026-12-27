package com.medihale.birim;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.medihale.KuralHatasi;
import com.medihale.Teklif;
import com.medihale.TeklifSonucu;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TeklifTest {

    private static Teklif teklif(String fiyat, int teslimGunu, String aciklama) {
        return new Teklif(UUID.randomUUID(), 1, 2, "Test Medikal", 3, "Eldiven", Teklif.fiyat(fiyat), teslimGunu,
                aciklama, TeklifSonucu.BEKLIYOR);
    }

    @Test
    void birimFiyatSinirlariUygulanir() {
        assertDoesNotThrow(() -> teklif("0.01", 10, ""));
        assertDoesNotThrow(() -> teklif("10000000", 10, ""));
        assertThrows(KuralHatasi.class, () -> teklif("0", 10, ""));
        assertThrows(KuralHatasi.class, () -> teklif("-5", 10, ""));
        assertThrows(KuralHatasi.class, () -> teklif("10000000.01", 10, ""));
    }

    @Test
    void ucOndalikliFiyatKabulEdilmez() {
        assertThrows(KuralHatasi.class, () -> teklif("48.505", 10, ""));
        assertThrows(KuralHatasi.class, () -> teklif("12.500", 10, ""));
    }

    @Test
    void fiyatVirgulleDeYazilabilir() {
        assertEquals(new BigDecimal("48.50"), Teklif.fiyat(" 48,50 "));
    }

    @Test
    void sayiOlmayanFiyatKabulEdilmez() {
        for (String metin : new String[] {null, "", "elli", "1e5", "1.234,50", "48,5 TL"}) {
            assertThrows(KuralHatasi.class, () -> Teklif.fiyat(metin), String.valueOf(metin));
        }
    }

    @Test
    void toplamKurusuKurusunaHesaplanir() {
        assertEquals(new BigDecimal("0.30"), teklif("0.10", 10, "").toplam(3));
        assertEquals(new BigDecimal("242550.00"), teklif("48.51", 10, "").toplam(5000));
        assertEquals(new BigDecimal("9999999990000.00"), teklif("9999999.99", 10, "").toplam(1_000_000));
    }

    @Test
    void teslimSuresiSinirlariUygulanir() {
        assertDoesNotThrow(() -> teklif("10", 1, ""));
        assertDoesNotThrow(() -> teklif("10", 365, ""));
        assertThrows(KuralHatasi.class, () -> teklif("10", 0, ""));
        assertThrows(KuralHatasi.class, () -> teklif("10", 366, ""));
    }

    @Test
    void aciklamaBinKarakteriGecemez() {
        assertDoesNotThrow(() -> teklif("10", 5, "a".repeat(1000)));
        assertThrows(KuralHatasi.class, () -> teklif("10", 5, "a".repeat(1001)));
    }
}
