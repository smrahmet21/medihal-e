package com.medihale.ajan;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Set;

public final class KuralHakemi {

    private static final Set<String> KATEGORILER = Set.of("Cerrahi Malzeme", "Tıbbi Cihaz", "Laboratuvar",
            "İlaç", "Sarf Malzemesi", "Hastane Mobilyası");

    private KuralHakemi() {
    }

    public static boolean kabulEdilmeli(Senaryo s) {
        int baslik = s.baslik().strip().length();
        int aciklama = s.aciklama().strip().length();
        LocalDate yayin = tarih(s.yayinTarihi());
        LocalDate son = tarih(s.sonTarih());
        return baslik >= 3 && baslik <= 150
                && aciklama >= 10 && aciklama <= 2000
                && KATEGORILER.contains(s.kategori())
                && yayin != null && son != null && !son.isBefore(yayin);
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
