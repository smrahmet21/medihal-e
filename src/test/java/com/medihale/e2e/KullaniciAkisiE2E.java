package com.medihale.e2e;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medihale.Sunucu;
import com.medihale.Veritabani;
import java.time.Duration;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

class KullaniciAkisiE2E {

    private Sunucu sunucu;
    private WebDriver tarayici;
    private WebDriverWait bekle;
    private String adres;

    @BeforeEach
    void ac() throws Exception {
        sunucu = new Sunucu(new Veritabani("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1"), 0, true);
        sunucu.baslat();
        adres = "http://localhost:" + sunucu.port();
        ChromeOptions secenekler = new ChromeOptions();
        secenekler.addArguments("--headless=new", "--no-sandbox", "--disable-dev-shm-usage", "--window-size=1280,900");
        tarayici = new ChromeDriver(secenekler);
        bekle = new WebDriverWait(tarayici, Duration.ofSeconds(10));
    }

    @AfterEach
    void kapat() {
        if (tarayici != null) {
            tarayici.quit();
        }
        sunucu.close();
    }

    @Test
    void ziyaretciIhaleArayipDetayiniAcar() {
        tarayici.get(adres);
        yaz("ara", "eldiven");
        tikla("ara-dugme");

        bekle.until(ExpectedConditions.presenceOfElementLocated(By.id("sonuc")));
        assertEquals("3 ihale bulundu", metin("sonuc"));

        tarayici.findElement(By.linkText("Cerrahi Eldiven Alımı")).click();
        bekle.until(ExpectedConditions.presenceOfElementLocated(By.id("baslik")));
        assertEquals("Cerrahi Eldiven Alımı", metin("baslik"));
    }

    @Test
    void kurumIhaleAcincaIlgiliFirmaBildirimAlir() {
        uyeOl("FIRMA", "E2E Medikal", "firma@e2e.test");
        bekle.until(ExpectedConditions.presenceOfElementLocated(By.id("bildirim")));
        tarayici.get(adres + "/urun-ekle");
        yaz("ad", "Santrifüj cihazı");
        sec("kategori", "Laboratuvar");
        yaz("aciklama", "24 tüplü santrifüj");
        tikla("gonder");
        bekle.until(ExpectedConditions.urlContains("/firma/"));
        tikla("cikis");
        bekle.until(ExpectedConditions.presenceOfElementLocated(By.id("ara")));

        uyeOl("KURUM", "E2E Hastanesi", "kurum@e2e.test");
        bekle.until(ExpectedConditions.presenceOfElementLocated(By.id("baslik")));
        yaz("baslik", "Santrifüj Alımı");
        sec("kategori", "Laboratuvar");
        sec("istenenUrun", "Santrifüj cihazı");
        yaz("miktar", "3");
        yaz("aciklama", "Merkez laboratuvarı için santrifüj alınacaktır.");
        tarihYaz("yayinTarihi", LocalDate.now());
        tarihYaz("sonTarih", LocalDate.now().plusDays(10));
        tikla("gonder");
        bekle.until(ExpectedConditions.urlContains("/ihale/"));
        assertEquals("Santrifüj Alımı", metin("baslik"));
        tikla("cikis");
        bekle.until(ExpectedConditions.presenceOfElementLocated(By.id("ara")));

        tarayici.get(adres + "/giris");
        yaz("eposta", "firma@e2e.test");
        yaz("sifre", "sifre-12345");
        tikla("gonder");
        bekle.until(ExpectedConditions.presenceOfElementLocated(By.id("bildirim")));
        assertEquals("Bildirimler 1", metin("bildirim"));
        tikla("bildirim");
        bekle.until(ExpectedConditions.presenceOfElementLocated(By.id("bildirimler")));
        assertTrue(metin("bildirimler").contains("Laboratuvar alanında yeni ihale: Santrifüj Alımı"));
    }

    @Test
    void yanlisSifreHataMesajiGosterir() {
        tarayici.get(adres + "/giris");
        yaz("eposta", "olmayan@e2e.test");
        yaz("sifre", "yanlis-sifre");
        tikla("gonder");

        bekle.until(ExpectedConditions.presenceOfElementLocated(By.id("hata")));
        assertEquals("E-posta veya şifre hatalı.", metin("hata"));
    }

    private void uyeOl(String rol, String ad, String eposta) {
        tarayici.get(adres + "/kayit");
        sec("rol", rol);
        yaz("ad", ad);
        yaz("eposta", eposta);
        yaz("sifre", "sifre-12345");
        yaz("sehir", "Ankara");
        tikla("gonder");
    }

    private void yaz(String id, String metin) {
        tarayici.findElement(By.id(id)).sendKeys(metin);
    }

    private void tikla(String id) {
        tarayici.findElement(By.id(id)).click();
    }

    private String metin(String id) {
        return tarayici.findElement(By.id(id)).getText();
    }

    private void sec(String id, String deger) {
        tarayici.findElement(By.cssSelector("#" + id + " option[value='" + deger + "']")).click();
    }

    private void tarihYaz(String id, LocalDate tarih) {
        ((JavascriptExecutor) tarayici).executeScript(
                "document.getElementById(arguments[0]).value = arguments[1]", id, tarih.toString());
    }
}
