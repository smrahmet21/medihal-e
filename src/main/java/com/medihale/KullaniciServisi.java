package com.medihale;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class KullaniciServisi {

    private final Veritabani vt;

    public KullaniciServisi(Veritabani vt) {
        this.vt = vt;
    }

    public long kaydet(Rol rol, String ad, String eposta, String sifre, String sehir, String tanitim) {
        String temizAd = temiz(ad);
        String temizEposta = temiz(eposta).toLowerCase(Locale.ROOT);
        String temizSehir = temiz(sehir);
        String temizTanitim = temiz(tanitim);
        if (rol == null) {
            throw new KuralHatasi("Hesap türünü seçin.");
        }
        if (temizAd.length() < 2 || temizAd.length() > 120) {
            throw new KuralHatasi("Ad 2 ile 120 karakter arasında olmalı.");
        }
        if (!temizEposta.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+") || temizEposta.length() > 160) {
            throw new KuralHatasi("Geçerli bir e-posta adresi girin.");
        }
        if (sifre == null || sifre.length() < 8 || sifre.length() > 100) {
            throw new KuralHatasi("Şifre 8 ile 100 karakter arasında olmalı.");
        }
        if (temizSehir.isEmpty() || temizSehir.length() > 60) {
            throw new KuralHatasi("Şehir 1 ile 60 karakter arasında olmalı.");
        }
        if (temizTanitim.length() > 1000) {
            throw new KuralHatasi("Tanıtım en fazla 1000 karakter olabilir.");
        }
        if (epostaIleBul(temizEposta).isPresent()) {
            throw new KuralHatasi("Bu e-posta adresiyle bir hesap zaten var.");
        }
        return vt.ekle("INSERT INTO kullanici (rol, ad, eposta, sifre_ozeti, sehir, tanitim) VALUES (?, ?, ?, ?, ?, ?)",
                rol.name(), temizAd, temizEposta, Sifre.ozetle(sifre), temizSehir, temizTanitim);
    }

    public Optional<Kullanici> girisYap(String eposta, String sifre) {
        return epostaIleBul(temiz(eposta).toLowerCase(Locale.ROOT))
                .filter(k -> sifre != null && Sifre.dogruMu(sifre, k.sifreOzeti()));
    }

    public Optional<Kullanici> bul(long id) {
        return vt.sorgula("SELECT * FROM kullanici WHERE id = ?", KullaniciServisi::esle, id).stream().findFirst();
    }

    public List<Kullanici> firmalar() {
        return vt.sorgula("SELECT * FROM kullanici WHERE rol = 'FIRMA' ORDER BY ad", KullaniciServisi::esle);
    }

    private Optional<Kullanici> epostaIleBul(String eposta) {
        return vt.sorgula("SELECT * FROM kullanici WHERE eposta = ?", KullaniciServisi::esle, eposta)
                .stream().findFirst();
    }

    private static String temiz(String deger) {
        return deger == null ? "" : deger.strip();
    }

    private static Kullanici esle(ResultSet r) throws SQLException {
        return new Kullanici(r.getLong("id"), Rol.valueOf(r.getString("rol")), r.getString("ad"),
                r.getString("eposta"), r.getString("sifre_ozeti"), r.getString("sehir"), r.getString("tanitim"));
    }
}
