package com.medihale;

public final class Uygulama {

    private Uygulama() {
    }

    public static void main(String[] args) throws Exception {
        int port = Integer.parseInt(ayar("PORT", "8080"));
        String adres = ayar("DB_URL", "jdbc:h2:./data/medihale");
        Sunucu sunucu = new Sunucu(new Veritabani(adres), port, true);
        sunucu.baslat();
        System.out.println("MEDİHAL-E çalışıyor: http://localhost:" + sunucu.port());
    }

    static String ayar(String ad, String varsayilan) {
        String deger = System.getenv(ad);
        return deger == null || deger.isBlank() ? varsayilan : deger;
    }
}
