package com.medihale.birim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medihale.Ihale;
import com.medihale.IhaleDeposu;
import com.medihale.IhaleDurumu;
import com.medihale.IhaleServisi;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class IhaleServisiTest {

    private static final LocalDate BUGUN = LocalDate.of(2027, 1, 15);

    private final List<Ihale> bildirilenler = new ArrayList<>();
    private IhaleServisi servis;

    @BeforeEach
    void hazirla() {
        servis = new IhaleServisi(new BellekDeposu(), bildirilenler::add);
        servis.ekle(IhaleTest.ihale("CERRAHİ ELDİVEN ALIMI", "Cerrahi Malzeme", "Steril ürün alınacaktır.",
                BUGUN.minusDays(5), BUGUN.plusDays(5)));
        servis.ekle(IhaleTest.ihale("Tansiyon Aleti Alımı", "Tıbbi Cihaz", "Dijital cihaz alınacaktır.",
                BUGUN.plusDays(10), BUGUN.plusDays(20)));
    }

    @Test
    void aramaTurkceBuyukKucukHarfAyirmaz() {
        assertEquals(List.of("CERRAHİ ELDİVEN ALIMI"), basliklar(servis.ara("eldiven", "", null, BUGUN)));
    }

    @Test
    void bosAramaButunIhaleleriGetirir() {
        assertEquals(2, servis.ara("", "", null, BUGUN).size());
    }

    @Test
    void eslesmeyenAramaBosListeDondurur() {
        assertTrue(servis.ara("ambulans", "", null, BUGUN).isEmpty());
    }

    @Test
    void kategoriyeGoreSuzer() {
        assertEquals(List.of("Tansiyon Aleti Alımı"), basliklar(servis.ara("", "Tıbbi Cihaz", null, BUGUN)));
    }

    @Test
    void durumaGoreSuzer() {
        assertEquals(List.of("CERRAHİ ELDİVEN ALIMI"), basliklar(servis.ara("", "", IhaleDurumu.ACIK, BUGUN)));
    }

    @Test
    void yeniIhaleKayitNumarasiylaBildirilir() {
        assertEquals(List.of(1L, 2L), bildirilenler.stream().map(Ihale::id).toList());
    }

    private static List<String> basliklar(List<Ihale> liste) {
        return liste.stream().map(Ihale::baslik).toList();
    }

    private static class BellekDeposu implements IhaleDeposu {

        private final List<Ihale> liste = new ArrayList<>();

        @Override
        public long ekle(Ihale ihale) {
            liste.add(ihale);
            return liste.size();
        }

        @Override
        public List<Ihale> hepsi() {
            return liste;
        }

        @Override
        public Optional<Ihale> bul(long id) {
            return id >= 1 && id <= liste.size() ? Optional.of(liste.get((int) id - 1)) : Optional.empty();
        }
    }
}
