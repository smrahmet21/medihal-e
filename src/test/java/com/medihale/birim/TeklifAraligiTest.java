package com.medihale.birim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medihale.TeklifAraligi;
import com.medihale.TeklifAraligi.GecmisTeklif;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TeklifAraligiTest {

    private static Optional<TeklifAraligi> aralik(int firmaSayisi, String... fiyatlar) {
        List<GecmisTeklif> gecmis = new ArrayList<>();
        for (int i = 0; i < fiyatlar.length; i++) {
            gecmis.add(new GecmisTeklif(i % firmaSayisi, new BigDecimal(fiyatlar[i])));
        }
        return TeklifAraligi.hesapla(gecmis);
    }

    private static void degerler(TeklifAraligi a, String alt, String orta, String ust) {
        assertEquals(List.of(new BigDecimal(alt), new BigDecimal(orta), new BigDecimal(ust)),
                List.of(a.alt(), a.orta(), a.ust()));
    }

    @Test
    void yediTeklifinYuzde25Ve50Ve75Sirasindakiler() {
        TeklifAraligi a = aralik(3, "40", "42", "45", "48", "50", "55", "60").orElseThrow();

        degerler(a, "42", "48", "55");
        assertEquals(7, a.teklifSayisi());
    }

    @Test
    void tekliflerinSirasiSonucuDegistirmez() {
        degerler(aralik(3, "60", "42", "50", "40", "55", "48", "45").orElseThrow(), "42", "48", "55");
    }

    @Test
    void cokYuksekTekTeklifUstSiniriDegistirmez() {
        degerler(aralik(3, "40", "42", "45", "48", "50", "55", "6000").orElseThrow(), "42", "48", "55");
    }

    @Test
    void enAzBesTeklifGerekir() {
        assertTrue(aralik(4, "40", "42", "45", "48").isEmpty());
        degerler(aralik(3, "40", "42", "45", "48", "50").orElseThrow(), "42", "45", "48");
    }

    @Test
    void enAzUcFarkliFirmaGerekir() {
        assertTrue(aralik(2, "40", "42", "45", "48", "50").isEmpty());
        assertTrue(aralik(3, "40", "42", "45", "48", "50").isPresent());
    }

    @Test
    void gecmisYoksaAralikYok() {
        assertTrue(TeklifAraligi.hesapla(List.of()).isEmpty());
    }
}
