# Faz 8 - Rapor ve Sunum

[[Ana Plan]] | Önceki: [[Faz 7 - Pipeline ve Deploy]]

## Görevler

- [ ] README'nin giriş ve özellik bölümlerine kapalı teklifi ve teklif aralığını ekle.
- [ ] README'deki AI Agent bölümünü yeni döngüye göre güncelle.
- [ ] README'ye test klasörlerinin yapısını ekle.
- [ ] Şu ekran görüntülerini topla:
  - [ ] Bütün aşamaların geçtiği pipeline
  - [ ] Birim testinde duran pipeline: [27 Aralık denemesi](https://github.com/smrahmet21/medihal-e/actions/runs/52158430871)
  - [ ] Ajanın yakaladığı hatada duran pipeline ([[Faz 6 - AI Agent]], Adım 6)
  - [ ] Ajan raporu, "Teklif gizliliği" bölümüyle
  - [ ] Önerilen aralığın göründüğü teklif sayfası
- [ ] Sunumdan önce canlı siteyi aç. Ücretsiz planda site uyuyor, ilk açılış uzun sürebilir.
- [ ] Sunumdan hemen önce sitede bir kurum ve iki firma hesabı aç, firmalara aynı kategoride ürün ekle. Örnek hesapların şifresi rastgele olduğu için onlarla giriş yapılamaz. Site yeniden başlarsa açtığın hesaplar da silinir.
- [ ] Sunumu bir kez baştan sona prova et.

## Sunum sırası

1. Uygulama ne yapıyor? İhale aç, iki firmayla teklif ver, birinin diğerini göremediğini göster.
2. Push'tan deploy'a kadar akış.
3. Her test türünden bir örnek.
4. AI Agent: tasarım, döngü, yakaladığı hata. En çok zamanı buna ayır.
5. Testten kalan bir değişikliğin yayına çıkmadığı.

## Hazırlanman gereken sorular

- **Ajanın normal testten farkı ne?** Senaryoları gereksinimlerden kendisi çıkarıyor, denenmemiş kuralı görüp yeniden senaryo üretiyor. (Faz 6 bitince geçerli.)
- **Model yanlış karar verirse?** Geçti/kaldı kararını model değil `KuralHakemi` veriyor.
- **Teklif aralığı nasıl hesaplanıyor?** Aynı ürünün kapanmış ihalelerindeki birim fiyatlardan. Açık ihalelerin teklifleri kullanılmıyor, yoksa rakibin fiyatı tahmin edilebilirdi.
- **Aralığı neden yapay zekâ hesaplamıyor?** Sonuç her seferinde aynı ve açıklanabilir olmalı. Yapay zekâ projede test ajanı olarak çalışıyor.
- **Neden yerel model?** Ücretsiz, API anahtarı ve kota gerektirmiyor.
- **Model hiç yanıt vermezse?** Yeterli senaryo çıkmaz, aşama kalır ve deploy yapılmaz.

## Bitti sayılır

README güncel, bütün görüntüler hazır ve prova yapıldı.
