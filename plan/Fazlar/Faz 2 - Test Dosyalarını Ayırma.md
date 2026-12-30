# Faz 2 - Test Dosyalarını Ayırma

[[Ana Plan]] | Önceki: [[Faz 1 - Hazırlık]] | Sonraki: [[Faz 3 - Kapalı Teklif]]

Altı test dosyası aynı klasörde duruyordu. Her tür kendi klasörüne taşındı.

## Hedef yapı

```
src/test/java/com/medihale/
  birim/         IhaleTest, IhaleServisiTest, GuvenlikTest
  entegrasyon/   SunucuIT, VeritabaniIT
  e2e/           KullaniciAkisiE2E
  ajan/          KuralHakemiTest, TestAjaniTest   (Faz 6'da yazılacak)
```

Teklif testleri de bu yapıya eklenecek: `TeklifTest` ve `TeklifAraligiTest` birim, `TeklifIT` entegrasyon, `TeklifAkisiE2E` e2e klasörüne.

## Görevler

- [x] `birim`, `entegrasyon` ve `e2e` klasörlerini oluştur, dosyaları `git mv` ile taşı. `ajan` klasörü Faz 6'da ilk testiyle açılacak.
- [x] Taşınan dosyalarda `package` satırını güncelle, `com.medihale` sınıflarını `import` et.
- [x] `TestAjani.testAdlari` metodunda `Files.list` yerine `Files.walk` kullan ve yalnızca `.java` dosyalarını oku. Bu yapılmazsa ajan klasörü dosya gibi okumaya çalışır ve AI Agent aşaması hata verir.
- [x] Üç test komutunu ve ajanı çalıştır.
- [x] Commit ve push yap, pipeline'ın geçtiğini gör.

Dosya adlarının sonundaki `Test`, `IT` ve `E2E` ekleri kalsın. Pipeline testleri bu eklerle seçiyor, `ci.yml` değişmeyecek.

## Bitti sayılır

Test sayıları aynı kaldı (19 birim, 13 entegrasyon, 3 E2E) ve pipeline'da beş aşama geçti.
