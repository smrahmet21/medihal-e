# Unit Test

[[Ana Plan]] | Görev: [[Faz 5 - Eksik Testler]]

- **Araç:** JUnit 5
- **Klasör:** `src/test/java/com/medihale/birim/` ([[Faz 2 - Test Dosyalarını Ayırma]])
- **Komut:** `mvn test`

## Var olan (39 test)

- [x] `UrunTest` (3): ürün adı, açıklaması ve kategorisi
- [x] `TeklifAraligiTest` (6): alt, orta ve üst değer, uç fiyat, en az teklif ve firma sayısı
- [x] `IhaleTest` (14): ihale durumu, başlık ve açıklama sınırları, kategori, istenen ürün, miktar, tarih sırası
- [x] `TeklifTest` (7): fiyat, toplam tutar, teslim süresi, açıklama
- [x] `IhaleServisiTest` (6): arama, süzme, yeni ihale bildirimi
- [x] `GuvenlikTest` (3): şifre özeti, HTML kaçışı

## Teklif sistemi

[[Faz 3 - Kapalı Teklif]] ile birlikte, `TeklifTest`:

- [x] Birim fiyat 0,01 ve 10.000.000 kabul; 0, eksi ve 10.000.000,01 ret
- [x] Üç ondalıklı fiyat ret
- [x] Toplam tutar, miktar × birim fiyat olarak kuruşu kuruşuna doğru
- Yayın günü ve son gün sınırı [[Integration Test]] içinde, gün ilerletilerek deneniyor

`IhaleTest` içine:

- [x] Miktar 1 ve 1.000.000 kabul, 0 ve 1.000.001 ret
- [x] Başka kategorinin ürünü ret

[[Faz 4 - Teklif Aralığı]] ile birlikte, `TeklifAraligiTest`:

- [x] Nottaki 7 fiyatlık örnek 210.000, 240.000 ve 275.000 TL verir
- [x] 4 teklif varken aralık yok, 3 farklı firmadan 5 teklif varken var
- [x] 5 teklif yalnızca 2 firmadan geldiyse aralık yok
- [x] Örnekteki 60 TL yerine 6.000 TL yazılırsa üst sınır değişmez

## Faz 5'te eklenenler

Yeni dosya: `UrunTest`

- [x] Ürün adı 2 ve 120 karakterde kabul, 1 ve 121 karakterde ret
- [x] Ürün açıklaması boşken ve 501 karakterde ret
- [x] Listede olmayan ürün kategorisi ret

`IhaleTest` içine:

- [x] Yayın tarihi veya son tarih boşsa ret
