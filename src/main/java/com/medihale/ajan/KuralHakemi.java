package com.medihale.ajan;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

public final class KuralHakemi {

    // Uygulamadaki listeden bilerek alınmadı: hakem, sitenin listesindeki hatayı da yakalayabilmeli.
    private static final Map<String, List<String>> URUNLER = Map.of(
            "Cerrahi Malzeme", List.of("Cerrahi eldiven", "Ameliyat önlüğü", "Dikiş ipliği"),
            "Tıbbi Cihaz", List.of("Tansiyon aleti", "Hasta monitörü", "Ateş ölçer"),
            "Laboratuvar", List.of("Biyokimya kiti", "Santrifüj cihazı", "Kan alma tüpü"),
            "İlaç", List.of("Serum fizyolojik", "Ağrı kesici", "Antibiyotik"),
            "Sarf Malzemesi", List.of("Cerrahi maske", "Serum seti", "Enjektör"),
            "Hastane Mobilyası", List.of("Hasta yatağı", "Sedye", "Tekerlekli sandalye"));

    private KuralHakemi() {
    }

    public static boolean kabulEdilmeli(Senaryo s) {
        int baslik = s.baslik().strip().length();
        int aciklama = s.aciklama().strip().length();
        LocalDate yayin = tarih(s.yayinTarihi());
        LocalDate son = tarih(s.sonTarih());
        return baslik >= 3 && baslik <= 150
                && aciklama >= 10 && aciklama <= 2000
                && URUNLER.getOrDefault(s.kategori(), List.of()).contains(s.istenenUrun())
                && miktarUygun(s.miktar().strip())
                && yayin != null && son != null && !son.isBefore(yayin);
    }

    private static boolean miktarUygun(String metin) {
        return metin.matches("\\d{1,9}") && Integer.parseInt(metin) >= 1 && Integer.parseInt(metin) <= 1_000_000;
    }

    private static LocalDate tarih(String metin) {
        try {
            LocalDate t = LocalDate.parse(metin.strip());
            return t.getYear() < 2000 || t.getYear() > 2100 ? null : t;
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
