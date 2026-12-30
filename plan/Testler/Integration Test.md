# Integration Test

[[Ana Plan]] | Görev: [[Faz 5 - Eksik Testler]]

- **Araç:** JUnit 5, H2 bellek veritabanı, HttpClient
- **Klasör:** `src/test/java/com/medihale/entegrasyon/` ([[Faz 2 - Test Dosyalarını Ayırma]])
- **Komut:** `mvn test "-Dtest=*IT"`

## Var olan (42 test)

- [x] `TeklifAraligiIT` (6): hangi tekliflerin hesaba girdiği, aralığı kimin gördüğü
- [x] `TeklifIT` (16): teklif verme, değiştirme, geri çekme, gizlilik, kazanan seçme
- [x] `SunucuIT` (14): sağlık adresi, API ve süzme, giriş, çıkış ve yetki, eksik alanlar, hatalı tarih, yıl sınırı, HTML, 404
- [x] `VeritabaniIT` (6): kayıt ve okuma, SQL enjeksiyonu, aynı e-posta, giriş, bildirim

## Teklif sistemi

[[Faz 3 - Kapalı Teklif]] ile birlikte, `TeklifIT`:

- [x] Kategoride ürünü olmayan firma ve kurum hesabı teklif veremez
- [x] Giriş yapmayan kullanıcı giriş sayfasına yönlenir
- [x] İkinci gönderim yeni kayıt açmaz, var olan teklifi değiştirir
- [x] Kapanmış ihaleye teklif verilemez

Gizlilik, en önemli testler:

- [x] Başka firmanın teklif adresi 404 döner
- [x] Rakip firmanın gördüğü ihale sayfasında ve API'de teklif bilgisi ve sayısı yok
- [x] Kurum açık ihalede tutarı göremez, kapanınca görür
- [x] Başka kurum kapanmış ihalenin tekliflerini göremez
- [x] Kaybeden firmanın bildiriminde kazananın adı ve fiyatı yok

[[Faz 4 - Teklif Aralığı]] ile birlikte:

- [x] Açık ihaleye verilen teklif önerilen aralığı değiştirmez
- [x] Başka ürünün ve 12 aydan eski ihalelerin teklifleri hesaba girmez

## Faz 5'te eklenenler

`SunucuIT` içine:

- [x] Kurum hesabı ürün ekleyemez, 403 döner
- [x] Çıkış yapan kullanıcı ihale ekleyemez, giriş sayfasına yönlenir
- [x] API kategoriye ve duruma göre süzer
- [x] 8 karakterden kısa şifreyle kayıt reddedilir
- [x] Çıkıştan sonra eski oturum anahtarı kullanılamaz
- [x] Bir alanı hiç gönderilmeyen form 400 döner. Bu test yazılırken kategorisiz formun 500 verdiği bulundu ve düzeltildi

## Ajan gösteriminden sonra

- [x] Yılı 1999 ve 2101 olan tarih reddedilir, 2000 ve 2100 kabul edilir

Bu açığı ajan buldu ([[Faz 6 - AI Agent]], Adım 6). Test, gösterimden sonra yazıldı.
