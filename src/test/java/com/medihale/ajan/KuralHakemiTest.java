package com.medihale.ajan;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class KuralHakemiTest {

    /** Kurallara uyan ihalenin, verilen alanları değiştirilmiş hali: "alan", "değer", "alan", "değer"... */
    static Senaryo senaryo(String... degisen) {
        Map<String, String> f = new HashMap<>(Map.of("baslik", "Eldiven Alımı", "kategori", "Cerrahi Malzeme",
                "istenenUrun", "Cerrahi eldiven", "miktar", "100", "aciklama", "Steril eldiven alınacaktır.",
                "yayinTarihi", "2027-03-01", "sonTarih", "2027-03-15"));
        for (int i = 0; i < degisen.length; i += 2) {
            f.put(degisen[i], degisen[i + 1]);
        }
        return new Senaryo("Test", "G7", "", f.get("baslik"), f.get("kategori"), f.get("istenenUrun"), f.get("miktar"),
                f.get("aciklama"), f.get("yayinTarihi"), f.get("sonTarih"), "KABUL");
    }

    private static void ihlal(List<String> beklenen, String... degisen) {
        assertEquals(beklenen, KuralHakemi.ihlaller(senaryo(degisen)), String.join(" ", degisen));
    }

    @Test
    void kurallaraUyanIhaleKabulEdilir() {
        ihlal(List.of());
        ihlal(List.of(), "sonTarih", "2027-03-01");
        ihlal(List.of(), "baslik", "  abc  ");
        ihlal(List.of(), "miktar", "1000000");
    }

    @Test
    void herKuralKendiNumarasiylaBildirilir() {
        ihlal(List.of("G1"), "baslik", " ab ");
        ihlal(List.of("G2"), "aciklama", "kısa");
        ihlal(List.of("G3"), "kategori", "Gıda");
        ihlal(List.of("G4"), "sonTarih", "15.03.2027");
        ihlal(List.of("G4"), "yayinTarihi", "");
        ihlal(List.of("G5"), "sonTarih", "2027-02-28");
        ihlal(List.of("G8"), "sonTarih", "2101-01-01");
        ihlal(List.of("G8"), "yayinTarihi", "1999-12-31");
        ihlal(List.of("G9"), "istenenUrun", "Hasta yatağı");
        for (String miktar : new String[] {"0", "-1", "1000001", "2.5", "on", ""}) {
            ihlal(List.of("G9"), "miktar", miktar);
        }
    }

    @Test
    void birdenCokIhlalBirlikteBildirilir() {
        ihlal(List.of("G1", "G5"), "baslik", "a", "sonTarih", "2027-01-01");
    }

    @Test
    void tekKuraliBozanSenaryoOKuraliDener() {
        assertEquals(Set.of("G8"), KuralHakemi.denenen(senaryo("sonTarih", "2101-01-01")));
        assertEquals(Set.of("G3"), KuralHakemi.denenen(senaryo("kategori", "Gıda")));
    }

    @Test
    void birdenCokKuraliBozanSenaryoHicbiriniDenemisSayilmaz() {
        assertEquals(Set.of(), KuralHakemi.denenen(senaryo("baslik", "a", "sonTarih", "2101-01-01")));
    }

    @Test
    void kabulEdilenIhaleAramayiHtmlliyseGosterimiDeDener() {
        assertEquals(Set.of("G7"), KuralHakemi.denenen(senaryo()));
        assertEquals(Set.of("G6", "G7"), KuralHakemi.denenen(senaryo("baslik", "<b>Eldiven</b> Alımı")));
        assertEquals(Set.of("G7"), KuralHakemi.denenen(senaryo("aciklama", "Miktar < 5000 olabilir, teslim > 10 gün")));
    }
}
