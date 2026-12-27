package com.medihale;

import java.util.List;

public class BildirimServisi {

    private final Veritabani vt;

    public BildirimServisi(Veritabani vt) {
        this.vt = vt;
    }

    public void yeniIhale(Ihale ihale) {
        vt.guncelle("INSERT INTO bildirim (kullanici_id, ihale_id, metin) "
                        + "SELECT DISTINCT k.id, CAST(? AS BIGINT), CAST(? AS VARCHAR) FROM kullanici k "
                        + "JOIN urun u ON u.firma_id = k.id WHERE k.rol = 'FIRMA' AND u.kategori = ?",
                ihale.id(), ihale.kategori() + " alanında yeni ihale: " + ihale.baslik(), ihale.kategori());
    }

    public void ihaleSonucu(long firmaId, Ihale ihale, boolean kazandi) {
        vt.guncelle("INSERT INTO bildirim (kullanici_id, ihale_id, metin) VALUES (?, ?, ?)", firmaId, ihale.id(),
                ihale.baslik() + (kazandi ? ": teklifiniz kazandı." : ": bu ihaleyi kazanamadınız."));
    }

    public List<Bildirim> listele(long kullaniciId) {
        return vt.sorgula("SELECT * FROM bildirim WHERE kullanici_id = ? ORDER BY id DESC",
                r -> new Bildirim(r.getLong("id"), r.getLong("ihale_id"), r.getString("metin"),
                        r.getBoolean("okundu")), kullaniciId);
    }

    public int okunmamisSayisi(long kullaniciId) {
        return vt.sorgula("SELECT COUNT(*) FROM bildirim WHERE kullanici_id = ? AND NOT okundu",
                r -> r.getInt(1), kullaniciId).get(0);
    }

    public void hepsiniOkunduYap(long kullaniciId) {
        vt.guncelle("UPDATE bildirim SET okundu = TRUE WHERE kullanici_id = ?", kullaniciId);
    }
}
