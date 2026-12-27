package com.medihale.ajan;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

/** İhale formunda geçti/kaldı kararını veren, uygulama kodunu kullanmayan bağımsız hakem. */
public final class KuralHakemi {

    // Uygulamadaki listeden bilerek alınmadı: hakem, sitenin listesindeki hatayı da yakalayabilmeli.
    private static final Map<String, List<String>> URUNLER = Map.of(
            "Cerrahi Malzeme", List.of("Cerrahi eldiven", "Ameliyat önlüğü", "Dikiş ipliği"),
            "Tıbbi Cihaz", List.of("Tansiyon aleti", "Hasta monitörü", "Ateş ölçer"),
            "Laboratuvar", List.of("Biyokimya kiti", "Santrifüj cihazı", "Kan alma tüpü"),
            "İlaç", List.of("Serum fizyolojik", "Ağrı kesici", "Antibiyotik"),
            "Sarf Malzemesi", List.of("Cerrahi maske", "Serum seti", "Enjektör"),
            "Hastane Mobilyası", List.of("Hasta yatağı", "Sedye", "Tekerlekli sandalye"));
    private static final Pattern HTML = Pattern.compile("<\\w[^>]*>");

    private KuralHakemi() {
    }

    /** Boş liste, ihalenin kabul edilmesi gerektiği anlamına gelir. */
    public static List<String> ihlaller(Senaryo s) {
        List<String> ihlal = new ArrayList<>();
        ekle(ihlal, "G1", arasinda(s.baslik().strip().length(), 3, 150));
        ekle(ihlal, "G2", arasinda(s.aciklama().strip().length(), 10, 2000));
        // Kategori geçersizken ürün listesi de yoktur; ikisini birden saymak G3'ü hiç denenmemiş gösterirdi.
        boolean kategoriVar = URUNLER.containsKey(s.kategori());
        ekle(ihlal, "G3", kategoriVar);
        LocalDate yayin = tarih(s.yayinTarihi());
        LocalDate son = tarih(s.sonTarih());
        ekle(ihlal, "G4", yayin != null && son != null);
        ekle(ihlal, "G5", yayin == null || son == null || !son.isBefore(yayin));
        ekle(ihlal, "G8", yilUygun(yayin) && yilUygun(son));
        ekle(ihlal, "G9", miktarUygun(s.miktar().strip())
                && (!kategoriVar || URUNLER.get(s.kategori()).contains(s.istenenUrun())));
        return ihlal;
    }

    /**
     * Senaryonun gerçekten denediği kurallar. Site ilk hatada durduğu için birden çok kuralı bozan senaryo hiçbirini
     * denemiş sayılmaz.
     */
    public static Set<String> denenen(Senaryo s) {
        List<String> ihlal = ihlaller(s);
        if (ihlal.size() > 1) {
            return Set.of();
        }
        Set<String> denenen = new TreeSet<>(ihlal);
        if (ihlal.isEmpty()) {
            denenen.add("G7");
            if (HTML.matcher(s.baslik() + " " + s.aciklama()).find()) {
                denenen.add("G6");
            }
        }
        return denenen;
    }

    private static void ekle(List<String> ihlal, String kural, boolean uyuyor) {
        if (!uyuyor) {
            ihlal.add(kural);
        }
    }

    private static boolean arasinda(int sayi, int enAz, int enCok) {
        return sayi >= enAz && sayi <= enCok;
    }

    private static boolean miktarUygun(String metin) {
        return metin.matches("\\d{1,9}") && arasinda(Integer.parseInt(metin), 1, 1_000_000);
    }

    private static boolean yilUygun(LocalDate tarih) {
        return tarih == null || arasinda(tarih.getYear(), 2000, 2100);
    }

    private static LocalDate tarih(String metin) {
        try {
            return LocalDate.parse(metin.strip());
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
