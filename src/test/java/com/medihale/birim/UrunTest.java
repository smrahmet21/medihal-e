package com.medihale.birim;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.medihale.KuralHatasi;
import com.medihale.Urun;
import org.junit.jupiter.api.Test;

class UrunTest {

    private static Urun urun(String ad, String kategori, String aciklama) {
        return new Urun(0, 1, ad, kategori, aciklama);
    }

    @Test
    void adUzunlukSinirlariUygulanir() {
        assertThrows(KuralHatasi.class, () -> urun("a", "İlaç", "Kutu"));
        assertDoesNotThrow(() -> urun("ab", "İlaç", "Kutu"));
        assertDoesNotThrow(() -> urun("a".repeat(120), "İlaç", "Kutu"));
        assertThrows(KuralHatasi.class, () -> urun("a".repeat(121), "İlaç", "Kutu"));
    }

    @Test
    void aciklamaUzunlukSinirlariUygulanir() {
        assertThrows(KuralHatasi.class, () -> urun("Serum", "İlaç", "   "));
        assertThrows(KuralHatasi.class, () -> urun("Serum", "İlaç", null));
        assertDoesNotThrow(() -> urun("Serum", "İlaç", "a".repeat(500)));
        assertThrows(KuralHatasi.class, () -> urun("Serum", "İlaç", "a".repeat(501)));
    }

    @Test
    void listedeOlmayanUrunKategorisiKabulEdilmez() {
        assertThrows(KuralHatasi.class, () -> urun("Serum", "Gıda", "Kutu"));
        assertThrows(KuralHatasi.class, () -> urun("Serum", null, "Kutu"));
    }
}
