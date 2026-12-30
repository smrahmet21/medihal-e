package com.medihale.ajan;

import com.medihale.ajan.TeklifSenaryosu.Adim;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Kapalı teklif kurallarını uygulamadan bağımsız bilir. Senaryonun adımlarını sırayla izler, sitenin her adımda ne
 * yapması gerektiğini ve kimin hangi teklifi görebileceğini söyler.
 */
final class TeklifHakemi {

    static final int IHALE_SURESI = 5;
    static final List<String> FIRMALAR = List.of("firmaA", "firmaB", "urunsuzFirma");
    static final List<String> HESAPLAR = List.of("firmaA", "firmaB", "urunsuzFirma", "kurum", "baskaKurum", "ziyaretci");

    static final String KABUL = "KABUL";
    static final String RED = "RED";
    static final String YASAK = "YASAK";
    static final String GIRIS = "GIRIS";
    static final String GORUNUR = "GORUNUR";
    static final String YOK = "YOK";

    private final Map<String, String> teklifler = new LinkedHashMap<>();
    private final Set<String> denenen = new LinkedHashSet<>();
    private int gun;
    private String kazanan = "";

    /** Adımın sitede vermesi gereken sonuç. Hakemin bildiği durumu da ilerletir. */
    String beklenen(Adim a) {
        return switch (a.islem()) {
            case "teklif_ver", "teklif_degistir" -> teklifVer(a);
            case "teklif_geri_cek" -> geriCek(a);
            case "teklif_oku" -> oku(a);
            case "kazanan_sec" -> kazananSec(a);
            case "ihale_oku" -> ihaleOku(a);
            case "gun_ilerlet" -> {
                gun += a.gun();
                yield "";
            }
            default -> throw new IllegalArgumentException(a.islem());
        };
    }

    boolean gorebilir(String kim, String kimin) {
        return kim.equals(kimin) || kim.equals("kurum") && kapali();
    }

    boolean kapali() {
        return gun > IHALE_SURESI;
    }

    int kapanmayaKalanGun() {
        return Math.max(0, IHALE_SURESI + 1 - gun);
    }

    Set<String> teklifVerenler() {
        return teklifler.keySet();
    }

    String kazanan() {
        return kazanan;
    }

    Set<String> denenen() {
        return denenen;
    }

    private String teklifVer(Adim a) {
        if (!FIRMALAR.contains(a.kim())) {
            return firmaDegil(a.kim());
        }
        List<String> ihlal = new ArrayList<>();
        if (a.kim().equals("urunsuzFirma")) {
            ihlal.add("G10");
        }
        if (kapali()) {
            ihlal.add("G11");
        }
        if (!fiyatUygun(a.birimFiyat())) {
            ihlal.add("G12");
        }
        if (!ihlal.isEmpty()) {
            if (ihlal.size() == 1) {
                denenen.add(ihlal.get(0));
            }
            return RED;
        }
        if (teklifler.put(a.kim(), a.birimFiyat()) != null) {
            denenen.add("G13");
        }
        return KABUL;
    }

    private String geriCek(Adim a) {
        if (!FIRMALAR.contains(a.kim())) {
            return firmaDegil(a.kim());
        }
        if (kapali()) {
            if (teklifler.containsKey(a.kim())) {
                denenen.add("G11");
            }
            return RED;
        }
        return teklifler.remove(a.kim()) == null ? RED : KABUL;
    }

    private String oku(Adim a) {
        if (a.kim().equals("ziyaretci")) {
            return GIRIS;
        }
        if (gorebilir(a.kim(), a.kimin())) {
            return GORUNUR;
        }
        denenen.add(FIRMALAR.contains(a.kim()) ? "G14" : "G15");
        return YOK;
    }

    /** İhale sayfası herkese açıktır ama başkasının teklifi orada da görünmemelidir. */
    private String ihaleOku(Adim a) {
        if (!a.kim().equals("ziyaretci") && teklifler.keySet().stream().anyMatch(kimin -> !gorebilir(a.kim(), kimin))) {
            denenen.add(FIRMALAR.contains(a.kim()) ? "G14" : "G15");
        }
        return GORUNUR;
    }

    private String kazananSec(Adim a) {
        if (a.kim().equals("ziyaretci")) {
            return GIRIS;
        }
        if (FIRMALAR.contains(a.kim())) {
            return YASAK;
        }
        if (a.kim().equals("kurum") && !kapali()) {
            denenen.add("G16");
            return RED;
        }
        if (!a.kim().equals("kurum") || !kazanan.isEmpty()) {
            return RED;
        }
        kazanan = a.kimin();
        if (teklifler.size() > 1) {
            denenen.add("G16");
        }
        return KABUL;
    }

    private static String firmaDegil(String kim) {
        return kim.equals("ziyaretci") ? GIRIS : YASAK;
    }

    private static boolean fiyatUygun(String metin) {
        String temiz = metin.strip().replace(',', '.');
        return temiz.matches("\\d{1,12}(\\.\\d{1,2})?")
                && new BigDecimal(temiz).compareTo(new BigDecimal("0.01")) >= 0
                && new BigDecimal(temiz).compareTo(new BigDecimal("10000000")) <= 0;
    }
}
