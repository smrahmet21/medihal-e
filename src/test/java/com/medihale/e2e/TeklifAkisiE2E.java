package com.medihale.e2e;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medihale.Sunucu;
import com.medihale.Veritabani;
import com.medihale.ajan.IlerleyenSaat;
import java.time.Duration;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

class TeklifAkisiE2E {

    private final IlerleyenSaat saat = new IlerleyenSaat();
    private Sunucu sunucu;
    private WebDriver tarayici;
    private WebDriverWait bekle;
    private String adres;

    @RegisterExtension
    final EkranGoruntusu kalincaGoruntuAl = new EkranGoruntusu(() -> tarayici);

    @BeforeEach
    void ac() throws Exception {
        sunucu = new Sunucu(new Veritabani("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1"), 0, true, saat);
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
    void ikiFirmaKapaliTeklifVerirKurumKazananiSecer() {
        firmaOl("Alfa Medikal", "alfa@e2e.test");
        cikis();
        firmaOl("Beta Medikal", "beta@e2e.test");
        cikis();
        uyeOl("KURUM", "E2E Hastanesi", "kurum@e2e.test");
        ihaleAc();
        String ihale = tarayici.getCurrentUrl();
        cikis();

        giris("alfa@e2e.test");
        tikla("bildirim");
        bekle(By.linkText("Cerrahi Malzeme alanında yeni ihale: Eldiven Alımı")).click();
        teklifVer("48.50");
        assertTrue(metin("teklif-ozeti").contains("242.500,00 TL"));
        tikla("tekliflerim");
        assertTrue(bekle(By.id("teklif-listesi")).getText().contains("Eldiven Alımı"));
        cikis();

        giris("beta@e2e.test");
        tarayici.get(ihale);
        bekle(By.id("teklif-gonder"));
        assertFalse(tarayici.getPageSource().contains("48,50"));
        assertFalse(tarayici.getPageSource().contains("Alfa Medikal"));
        teklifVer("45");
        cikis();

        giris("kurum@e2e.test");
        tarayici.get(ihale);
        assertTrue(bekle(By.id("teklif-sayisi")).getText().startsWith("2 teklif verildi."));
        assertFalse(tarayici.getPageSource().contains("48,50"));

        saat.ilerlet(6);
        tarayici.navigate().refresh();
        assertTrue(bekle(By.id("teklifler")).getText().contains("48,50 TL"));
        tarayici.findElement(By.xpath("//tr[contains(., 'Beta Medikal')]//button")).click();
        bekle(By.xpath("//tr[contains(., 'Beta Medikal') and contains(., 'Kazandı')]"));
        cikis();

        giris("beta@e2e.test");
        tarayici.get(ihale);
        assertEquals("Kazandı", bekle(By.id("teklif-sonucu")).getText());
        cikis();
        giris("alfa@e2e.test");
        tarayici.get(ihale);
        assertEquals("Kazanamadı", bekle(By.id("teklif-sonucu")).getText());
        assertFalse(tarayici.getPageSource().contains("Beta Medikal"));
    }

    @Test
    void firmaOnerilenAraligiGorurVeDisindaFiyatVerebilir() {
        firmaOl("Alfa Medikal", "alfa@e2e.test");
        tarayici.get(adres + "/ihaleler?durum=ACIK");
        bekle(By.linkText("Cerrahi Eldiven Alımı")).click();

        String aralik = bekle(By.id("aralik")).getText();
        for (String deger : new String[] {"225.000,00 TL", "240.000,00 TL", "275.000,00 TL", "6 teklife göre"}) {
            assertTrue(aralik.contains(deger), deger + " yok: " + aralik);
        }
        assertFalse(aralik.contains("Örnek Medikal"));

        teklifVer("30");
        assertTrue(metin("aralik-uyarisi").contains("önerilen aralığın altında"));
        assertTrue(metin("teklif-ozeti").contains("30,00 TL"));
    }

    private void firmaOl(String ad, String eposta) {
        uyeOl("FIRMA", ad, eposta);
        tarayici.get(adres + "/urun-ekle");
        yaz("ad", "Steril eldiven");
        sec("kategori", "Cerrahi Malzeme");
        yaz("aciklama", "50 çiftlik kutu");
        tikla("gonder");
        bekle.until(ExpectedConditions.urlContains("/firma/"));
    }

    private void uyeOl(String rol, String ad, String eposta) {
        tarayici.get(adres + "/kayit");
        sec("rol", rol);
        yaz("ad", ad);
        yaz("eposta", eposta);
        yaz("sifre", "sifre-12345");
        yaz("sehir", "Ankara");
        tikla("gonder");
        bekle(By.id("cikis"));
    }

    private void ihaleAc() {
        yaz("baslik", "Eldiven Alımı");
        sec("kategori", "Cerrahi Malzeme");
        sec("istenenUrun", "Cerrahi eldiven");
        yaz("miktar", "5000");
        yaz("aciklama", "Ameliyathane için eldiven alınacaktır.");
        tarihYaz("yayinTarihi", saat.bugun());
        tarihYaz("sonTarih", saat.bugun().plusDays(5));
        tikla("gonder");
        bekle.until(ExpectedConditions.urlContains("/ihale/"));
        bekle(By.id("teklif-sayisi"));
    }

    private void giris(String eposta) {
        tarayici.get(adres + "/giris");
        yaz("eposta", eposta);
        yaz("sifre", "sifre-12345");
        tikla("gonder");
        bekle(By.id("cikis"));
    }

    private void cikis() {
        tikla("cikis");
        bekle(By.linkText("Giriş yap"));
    }

    private void teklifVer(String fiyat) {
        bekle(By.id("birimFiyat")).sendKeys(fiyat);
        yaz("teslimGunu", "15");
        tikla("teklif-gonder");
        bekle(By.id("teklif-ozeti"));
    }

    private WebElement bekle(By neyi) {
        return bekle.until(ExpectedConditions.presenceOfElementLocated(neyi));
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
