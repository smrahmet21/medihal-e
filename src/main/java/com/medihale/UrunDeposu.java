package com.medihale;

import java.util.List;

public class UrunDeposu {

    private final Veritabani vt;

    public UrunDeposu(Veritabani vt) {
        this.vt = vt;
    }

    public long ekle(Urun u) {
        return vt.ekle("INSERT INTO urun (firma_id, ad, kategori, aciklama) VALUES (?, ?, ?, ?)",
                u.firmaId(), u.ad(), u.kategori(), u.aciklama());
    }

    public List<Urun> firmaninUrunleri(long firmaId) {
        return vt.sorgula("SELECT * FROM urun WHERE firma_id = ? ORDER BY id DESC",
                r -> new Urun(r.getLong("id"), r.getLong("firma_id"), r.getString("ad"),
                        r.getString("kategori"), r.getString("aciklama")), firmaId);
    }
}
