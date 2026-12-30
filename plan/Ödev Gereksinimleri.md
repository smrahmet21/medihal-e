# Ödev Gereksinimleri

Hocanın duyurusundaki maddeler ve projedeki karşılıkları. Ana sayfa: [[Ana Plan]]

## Akış

Code Commit -> Unit Test -> Integration Test -> E2E Test -> AI Agent Test -> Deploy

Bir aşama başarısız olursa sonrakiler çalışmaz, proje deploy edilmez ve hata raporlanır.

## Kontrol listesi

- [x] Java web uygulaması
- [x] Her push'ta pipeline'ın kendiliğinden başlaması (GitHub Actions)
- [x] JUnit ile birim testleri: [[Unit Test]]
- [x] Veritabanı, API ve servis entegrasyon testleri: [[Integration Test]]
- [x] Selenium ile uçtan uca testler: [[E2E Test]]
- [x] Test hatasında pipeline'ın durması
- [x] Docker ile paketleme, deploy ve deploy'un doğrulanması
- [x] Excel'e proje adı, açıklaması ve repo linkinin girilmesi: [[Faz 1 - Hazırlık]]

## AI Agent'tan beklenenler

| Hocanın verdiği örnek | Projedeki karşılığı |
|---|---|
| Gereksinimleri analiz edip senaryo üretmek | Senaryolar iki gereksinim dosyasından çıkar, istemde hazır test durumu yoktur |
| Mevcut testlere bakıp eksikleri bulmak | Denenmemiş kuralı görüp yeniden dener, normal testler için öneri yazar |
| Senaryoları uygulamada çalıştırmak | Senaryolar çalışan sitede denenir |
| Beklenmeyen davranışı ve hatayı bulmak | Silinen yıl kontrolünü yakaladı: [28 Aralık denemesi](https://github.com/smrahmet21/medihal-e/actions/runs/52190131095) |
| Buna ek olarak: kapalı teklifin gizliliğini zorlamak | Rakip firma, başka kurum ve ziyaretçi gibi davranır |
| Sonuçları analiz edip rapor üretmek | Raporda kural kapsamı, turlar ve hatalar vardır |
| Logları inceleyip olası nedeni yazmak | HTTP kodu, sayfadaki mesaj ve sunucu hatasından olası nedeni yazar |

Adımların ayrıntısı: [[Faz 6 - AI Agent]]
