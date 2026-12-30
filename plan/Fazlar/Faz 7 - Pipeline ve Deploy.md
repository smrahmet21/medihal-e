# Faz 7 - Pipeline ve Deploy

[[Ana Plan]] | Önceki: [[Faz 6 - AI Agent]] | Sonraki: [[Faz 8 - Rapor ve Sunum]]

Dosya: `.github/workflows/ci.yml`

## Hazır olanlar

- [x] Beş aşama sırayla çalışıyor, biri kalırsa sonrakiler atlanıyor
- [x] Test raporları indirilebilir dosya olarak saklanıyor
- [x] Ajan raporu çalışma özetinde görünüyor
- [x] Docker imajı önce deneniyor, sonra canlı siteye alınıyor
- [x] Canlı sitenin doğru commit'i çalıştırdığı `/saglik` adresinden doğrulanıyor

## Görevler

- [x] Unit, integration ve E2E sonuçlarını da çalışma özetine yaz: toplam, geçen, kalan. Bunu `.github/test-ozeti.pl` yapıyor. Kalan testin adı ve nedeni pipeline sayfasında hata olarak da çıkıyor.
- [x] E2E testi kalınca ekran görüntüsü al ve rapora ekle. Görüntü `e2e-test-raporu` dosyasının içindeki `ekran-goruntuleri` klasöründe.
- [x] Ajan aşamasının süresini izle. Faz 6'nın ilk halinde 33-56 dakika sürüyordu, şimdi GitHub'ın verdiği makineye göre 11-31 dakika sürüyor. Sınır 60 dakika.
- [x] Son halini `main` dalına gönder, canlı siteyi aç ve elle dene. 30 Aralık'ta bir kurum ve iki firma hesabıyla denendi: bildirim, teklif aralığı, kapalı teklif ve kurumun yalnızca teklif sayısını görmesi doğru çalıştı.

## Bitti sayılır

Hiçbir dosya indirmeden, yalnızca GitHub Actions sayfasına bakarak her aşamanın sonucu anlaşılıyor.
