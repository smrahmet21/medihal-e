package com.medihale;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class JdbcIhaleDeposu implements IhaleDeposu {

    private static final String SEC = "SELECT i.*, k.ad AS kurum FROM ihale i JOIN kullanici k ON k.id = i.kurum_id ";

    private final Veritabani vt;

    public JdbcIhaleDeposu(Veritabani vt) {
        this.vt = vt;
    }

    @Override
    public long ekle(Ihale i) {
        return vt.ekle("INSERT INTO ihale (kurum_id, baslik, kategori, istenen_urun, miktar, sartlar, aciklama, "
                        + "yayin_tarihi, son_tarih) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                i.kurumId(), i.baslik(), i.kategori(), i.istenenUrun(), i.miktar(), i.sartlar(), i.aciklama(),
                i.yayinTarihi(), i.sonTarih());
    }

    @Override
    public List<Ihale> hepsi() {
        return vt.sorgula(SEC + "ORDER BY i.id DESC", JdbcIhaleDeposu::esle);
    }

    @Override
    public Optional<Ihale> bul(long id) {
        return vt.sorgula(SEC + "WHERE i.id = ?", JdbcIhaleDeposu::esle, id).stream().findFirst();
    }

    private static Ihale esle(ResultSet r) throws SQLException {
        return new Ihale(r.getLong("id"), r.getLong("kurum_id"), r.getString("kurum"), r.getString("baslik"),
                r.getString("kategori"), r.getString("istenen_urun"), r.getInt("miktar"), r.getString("sartlar"),
                r.getString("aciklama"),
                r.getObject("yayin_tarihi", LocalDate.class), r.getObject("son_tarih", LocalDate.class));
    }
}
