package com.medihale;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import org.h2.jdbcx.JdbcConnectionPool;

public class Veritabani implements AutoCloseable {

    public interface Esleyici<T> {
        T esle(ResultSet satir) throws SQLException;
    }

    private static final String[] TABLOLAR = {
        """
        CREATE TABLE IF NOT EXISTS kullanici (
            id BIGINT AUTO_INCREMENT PRIMARY KEY,
            rol VARCHAR(10) NOT NULL,
            ad VARCHAR(120) NOT NULL,
            eposta VARCHAR(160) NOT NULL UNIQUE,
            sifre_ozeti VARCHAR(200) NOT NULL,
            sehir VARCHAR(60) NOT NULL,
            tanitim VARCHAR(1000) NOT NULL)
        """,
        """
        CREATE TABLE IF NOT EXISTS ihale (
            id BIGINT AUTO_INCREMENT PRIMARY KEY,
            kurum_id BIGINT NOT NULL REFERENCES kullanici(id),
            baslik VARCHAR(150) NOT NULL,
            kategori VARCHAR(40) NOT NULL,
            istenen_urun VARCHAR(60) NOT NULL,
            miktar INT NOT NULL,
            sartlar VARCHAR(1000) NOT NULL,
            aciklama VARCHAR(2000) NOT NULL,
            yayin_tarihi DATE NOT NULL,
            son_tarih DATE NOT NULL)
        """,
        """
        CREATE TABLE IF NOT EXISTS urun (
            id BIGINT AUTO_INCREMENT PRIMARY KEY,
            firma_id BIGINT NOT NULL REFERENCES kullanici(id),
            ad VARCHAR(120) NOT NULL,
            kategori VARCHAR(40) NOT NULL,
            aciklama VARCHAR(500) NOT NULL)
        """,
        """
        CREATE TABLE IF NOT EXISTS bildirim (
            id BIGINT AUTO_INCREMENT PRIMARY KEY,
            kullanici_id BIGINT NOT NULL REFERENCES kullanici(id),
            ihale_id BIGINT NOT NULL REFERENCES ihale(id),
            metin VARCHAR(300) NOT NULL,
            okundu BOOLEAN DEFAULT FALSE NOT NULL)
        """,
        """
        CREATE TABLE IF NOT EXISTS teklif (
            id UUID PRIMARY KEY,
            ihale_id BIGINT NOT NULL REFERENCES ihale(id),
            firma_id BIGINT NOT NULL REFERENCES kullanici(id),
            urun_id BIGINT NOT NULL REFERENCES urun(id),
            birim_fiyat DECIMAL(15, 2) NOT NULL,
            teslim_gunu INT NOT NULL,
            aciklama VARCHAR(1000) NOT NULL,
            sonuc VARCHAR(10) NOT NULL,
            UNIQUE (ihale_id, firma_id))
        """
    };

    private final JdbcConnectionPool havuz;

    public Veritabani(String adres) {
        havuz = JdbcConnectionPool.create(adres, "sa", "");
        for (String tablo : TABLOLAR) {
            guncelle(tablo);
        }
    }

    public <T> List<T> sorgula(String sql, Esleyici<T> esleyici, Object... degerler) {
        try (Connection b = havuz.getConnection(); PreparedStatement p = b.prepareStatement(sql)) {
            doldur(p, degerler);
            List<T> sonuc = new ArrayList<>();
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    sonuc.add(esleyici.esle(r));
                }
            }
            return sonuc;
        } catch (SQLException e) {
            throw new IllegalStateException("Sorgu çalışmadı: " + e.getMessage(), e);
        }
    }

    public long ekle(String sql, Object... degerler) {
        try (Connection b = havuz.getConnection();
             PreparedStatement p = b.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            doldur(p, degerler);
            p.executeUpdate();
            try (ResultSet r = p.getGeneratedKeys()) {
                r.next();
                return r.getLong(1);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Kayıt eklenemedi: " + e.getMessage(), e);
        }
    }

    public int guncelle(String sql, Object... degerler) {
        try (Connection b = havuz.getConnection(); PreparedStatement p = b.prepareStatement(sql)) {
            doldur(p, degerler);
            return p.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Güncelleme çalışmadı: " + e.getMessage(), e);
        }
    }

    private static void doldur(PreparedStatement p, Object... degerler) throws SQLException {
        for (int i = 0; i < degerler.length; i++) {
            p.setObject(i + 1, degerler[i]);
        }
    }

    @Override
    public void close() {
        havuz.dispose();
    }
}
