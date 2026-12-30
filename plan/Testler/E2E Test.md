# E2E Test

[[Ana Plan]] | Görev: [[Faz 5 - Eksik Testler]]

- **Araç:** Selenium, Chrome
- **Klasör:** `src/test/java/com/medihale/e2e/` ([[Faz 2 - Test Dosyalarını Ayırma]])
- **Komut:** `mvn test "-Dtest=*E2E"`

## Var olan (8 test)

`TeklifAkisiE2E` (2):

- [x] Firma önerilen aralığı görür, dışında fiyat verince uyarılır ama teklifi kaydedilir
- [x] İki firma kapalı teklif verir, birbirini göremez, kurum kazananı seçer, firmalar sonucunu görür

`KullaniciAkisiE2E` (6):

- [x] Ziyaretçi ihale arar ve ayrıntısını açar
- [x] Firma ürün ekler, kurum ihale açar, firma bildirim alır
- [x] Yanlış şifre hata mesajı gösterir

## Teklif sistemi

[[Faz 3 - Kapalı Teklif]] ve [[Faz 4 - Teklif Aralığı]] ile birlikte, `TeklifAkisiE2E`:

- [x] Kurum ihale açar, firma bildirimden ihaleye gider ve teklif verir, "Tekliflerim" sayfasında görür
- [x] İkinci firma aynı ihaleyi açar ve ilk firmanın teklifini görmez
- [x] İhale kapanınca kurum kazananı seçer, iki firma da kendi sonucunu görür
- [x] Firma ihale sayfasında önerilen aralığı görür

## Faz 5'te eklenenler

- [x] Kurum, son tarihi yayın tarihinden önce olan ihaleyi gönderir; hata mesajını görür ve yazdığı başlık formda kalır
- [x] Ziyaretçi ihaleleri kategoriye göre süzer
- [x] Ziyaretçi firma listesinden bir firmayı açar ve ürünlerini görür

Bu kadarı yeterli. E2E testleri yavaştır, ayrıntılı kural kontrolleri [[Unit Test]] içinde kalsın.
