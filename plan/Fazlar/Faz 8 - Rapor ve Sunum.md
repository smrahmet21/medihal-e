# Faz 8 - Rapor ve Sunum

[[Ana Plan]] | Önceki: [[Faz 7 - Pipeline ve Deploy]]

## Görevler

- [x] README'nin giriş ve özellik bölümlerine kapalı teklifi ve teklif aralığını ekle.
- [x] README'deki AI Agent bölümünü yeni döngüye göre güncelle.
- [x] README'ye test klasörlerinin yapısını ekle.
- [x] Şu ekran görüntülerini topla (hepsi `belgeler` klasöründe):
  - [x] Bütün aşamaların geçtiği pipeline: `pipeline-gecti.png`
  - [x] Birim testinde duran pipeline: `pipeline-birim-kaldi.png` ([27 Aralık denemesi](https://github.com/smrahmet21/medihal-e/actions/runs/52158430871))
  - [x] Ajanın yakaladığı hatada duran pipeline: `pipeline-ajan-hata.png` ([[Faz 6 - AI Agent]], Adım 6)
  - [x] Ajan raporu, "Teklif gizliliği" bölümüyle: `ornek-ajan-raporu.md`. Görüntü yerine raporun kendisi, GitHub'da tablo olarak açılıyor.
  - [x] Önerilen aralığın göründüğü teklif sayfası: `teklif-araligi.png`
- [ ] Sunumdan önce canlı siteyi aç. Ücretsiz planda site uyuyor, ilk açılış uzun sürebilir.
- [ ] Sunumdan hemen önce sitede bir kurum ve iki firma hesabı aç, firmalara aynı kategoride ürün ekle. Örnek hesapların şifresi rastgele olduğu için onlarla giriş yapılamaz. Site yeniden başlarsa açtığın hesaplar da silinir.
- [ ] Sunumu bir kez baştan sona prova et.

## Sunum sırası

1. Uygulama ne yapıyor? İhale aç, iki firmayla teklif ver, birinin diğerini göremediğini göster.
2. Push'tan deploy'a kadar akış.
3. Her test türünden bir örnek.
4. AI Agent: tasarım, döngü, yakaladığı hata. En çok zamanı buna ayır.
5. Testten kalan bir değişikliğin yayına çıkmadığı.

## Canlı gösterim adımları

Üç hesabı ayrı tarayıcılarda aç (örneğin Chrome, Edge ve bir gizli pencere), yoksa her seferinde çıkış yapman gerekir.

1. İki firma hesabına da Cerrahi Malzeme kategorisinde bir ürün ekle.
2. Kurum hesabıyla ihale aç: kategori Cerrahi Malzeme, ürün **Cerrahi eldiven**, miktar 5000, yayın tarihi o gün, son tarih birkaç gün sonrası. Teklif aralığı yalnızca geçmiş verisi olan ürünlerde çıkar: Cerrahi eldiven ve Tansiyon aleti.
3. Birinci firmayla bildirimi göster, ihaleye gir, önerilen aralığı göster ve teklif ver.
4. İkinci firmayla aynı ihaleyi aç: ilk firmanın teklifi ve teklif sayısı görünmez. Bu firmayla da teklif ver.
5. Kurum hesabına dön: yalnızca "2 teklif verildi" yazar, fiyatlar görünmez (`kurum-acikken.png`).

Kazanan ancak son tarih geçince seçilir, bu yüzden aynı gün canlı gösterilemez. Bu adımı `TeklifAkisiE2E` testi doğruluyor, onu göster.

Pipeline 15-35 dakika sürer. Sunumda bitmiş çalışmaları aç, yeni push'un bitmesini bekleme.

## Hazırlanman gereken sorular

- **Ajanın normal testten farkı ne?** Senaryoları gereksinimlerden kendisi çıkarıyor, denenmemiş kuralı görüp yeniden senaryo üretiyor. Aynı testi her seferinde tekrarlamıyor.
- **Model yanlış karar verirse?** Geçti/kaldı kararını model değil `KuralHakemi` ve `TeklifHakemi` sınıfları veriyor.
- **Ajan her kuralı deniyor mu?** Hayır. 30 Aralık'taki son çalışmalarda 16 kuraldan 10 ile 15 arasını denedi. Denenmeyeni ve nedenini rapora yazıyor. Hepsi zaten birim ve entegrasyon testlerinde de var.
- **Teklif aralığı nasıl hesaplanıyor?** Aynı ürünün kapanmış ihalelerindeki birim fiyatlardan. Açık ihalelerin teklifleri kullanılmıyor, yoksa rakibin fiyatı tahmin edilebilirdi.
- **Aralığı neden yapay zekâ hesaplamıyor?** Sonuç her seferinde aynı ve açıklanabilir olmalı. Yapay zekâ projede test ajanı olarak çalışıyor.
- **Neden yerel model?** Ücretsiz, API anahtarı ve kota gerektirmiyor.
- **Model hiç yanıt vermezse?** Yeterli senaryo çıkmaz, aşama kalır ve deploy yapılmaz.

## Bitti sayılır

README güncel, bütün görüntüler hazır ve prova yapıldı.
