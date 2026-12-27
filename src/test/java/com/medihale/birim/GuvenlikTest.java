package com.medihale.birim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medihale.Sayfa;
import com.medihale.Sifre;
import org.junit.jupiter.api.Test;

class GuvenlikTest {

    @Test
    void sifreDuzMetinOlarakSaklanmaz() {
        String ozet = Sifre.ozetle("gizli-sifre-1");

        assertFalse(ozet.contains("gizli-sifre-1"));
        assertNotEquals(ozet, Sifre.ozetle("gizli-sifre-1"));
    }

    @Test
    void yalnizcaDogruSifreEslesir() {
        String ozet = Sifre.ozetle("gizli-sifre-1");

        assertTrue(Sifre.dogruMu("gizli-sifre-1", ozet));
        assertFalse(Sifre.dogruMu("gizli-sifre-2", ozet));
    }

    @Test
    void htmlKarakterleriZararsizHaleGetirilir() {
        assertEquals("&lt;script&gt;&quot;&#39;&amp;", Sayfa.kacis("<script>\"'&"));
    }
}
