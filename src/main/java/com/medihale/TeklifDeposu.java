package com.medihale;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Yetki kontrolü yapmaz. Tekliflere yalnızca {@link TeklifServisi} üzerinden erişilir. */
class TeklifDeposu {

    private static final String SEC = "SELECT t.*, k.ad AS firma, u.ad AS urun FROM teklif t "
            + "JOIN kullanici k ON k.id = t.firma_id JOIN urun u ON u.id = t.urun_id ";

    private final Veritabani vt;

    TeklifDeposu(Veritabani vt) {
        this.vt = vt;
    }

    void kaydet(Teklif t) {
        int degisen = vt.guncelle("UPDATE teklif SET urun_id = ?, birim_fiyat = ?, teslim_gunu = ?, aciklama = ? "
                        + "WHERE ihale_id = ? AND firma_id = ?",
                t.urunId(), t.birimFiyat(), t.teslimGunu(), t.aciklama(), t.ihaleId(), t.firmaId());
        if (degisen == 0) {
            vt.guncelle("INSERT INTO teklif (id, ihale_id, firma_id, urun_id, birim_fiyat, teslim_gunu, aciklama, sonuc) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                    t.id(), t.ihaleId(), t.firmaId(), t.urunId(), t.birimFiyat(), t.teslimGunu(), t.aciklama(),
                    t.sonuc().name());
        }
    }

    int sil(long ihaleId, long firmaId) {
        return vt.guncelle("DELETE FROM teklif WHERE ihale_id = ? AND firma_id = ?", ihaleId, firmaId);
    }

    void sonucla(long ihaleId, UUID kazanan) {
        vt.guncelle("UPDATE teklif SET sonuc = CASE WHEN id = ? THEN 'KAZANDI' ELSE 'KAYBETTI' END WHERE ihale_id = ?",
                kazanan, ihaleId);
    }

    Optional<Teklif> bul(UUID id) {
        return vt.sorgula(SEC + "WHERE t.id = ?", TeklifDeposu::esle, id).stream().findFirst();
    }

    List<Teklif> ihalenin(long ihaleId) {
        return vt.sorgula(SEC + "WHERE t.ihale_id = ? ORDER BY t.birim_fiyat, k.ad", TeklifDeposu::esle, ihaleId);
    }

    List<Teklif> firmanin(long firmaId) {
        return vt.sorgula(SEC + "WHERE t.firma_id = ? ORDER BY t.ihale_id DESC", TeklifDeposu::esle, firmaId);
    }

    private static Teklif esle(ResultSet r) throws SQLException {
        return new Teklif(r.getObject("id", UUID.class), r.getLong("ihale_id"), r.getLong("firma_id"),
                r.getString("firma"), r.getLong("urun_id"), r.getString("urun"), r.getBigDecimal("birim_fiyat"),
                r.getInt("teslim_gunu"), r.getString("aciklama"), TeklifSonucu.valueOf(r.getString("sonuc")));
    }
}
