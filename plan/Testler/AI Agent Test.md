# AI Agent Test

[[Ana Plan]] | Görev: [[Faz 6 - AI Agent]] | Yapı: [[AI Agent Tasarımı]]

İki ayrı şey var:

1. **Ajanın uygulamayı test etmesi:** pipeline'ın 4. aşaması. Gerçek model kullanır.
2. **Ajanın kendisinin test edilmesi:** 29 JUnit testi. Sahte model kullanır, birim testleriyle birlikte 1. aşamada çalışır.

## 1. Ajanın çalışması

- **Araç:** Ollama, qwen2.5:7b
- **Kod:** `src/main/java/com/medihale/ajan/`
- **Komut:** `mvn compile exec:java "-Dexec.mainClass=com.medihale.ajan.TestAjani"`
- **Rapor:** `target/ajan-raporu.md`

## 2. Ajanın testleri

Klasör: `src/test/java/com/medihale/ajan/`

`KuralHakemiTest`

- [x] Kurallara uyan ihale kabul edilir
- [x] Kısa başlık, kısa açıklama, yanlış kategori ve ters tarih ayrı ayrı reddedilir
- [x] Bozuk biçimli tarih ve 2101 yılı reddedilir
- [x] İhlal edilen kuralların numaraları doğru döner (Adım 2'den sonra)

`TestAjaniTest`: `DilModeli` sınıfından türeyen, `sor` metodu hazır yanıt döndüren bir sahte model kullan.

- [x] Geçerli senaryolarla ajan başarılı biter ve rapor dosyası oluşur
- [x] Model bozuk JSON döndürürse ajan yeniden dener
- [x] Model hiç senaryo üretemezse ajan başarısız biter
- [x] Denenmeyen kural varsa ajan ikinci turu başlatır (Adım 4'ten sonra)
- [x] 3 turdan sonra eksik kalan kural raporda uyarı olarak görünür (Adım 4'ten sonra)
- [x] Listede olmayan işlem atlanır ve rapora yazılır (Adım 7'den sonra)

`TeklifHakemiTest` (Adım 7 ile birlikte)

- [x] Gizli kelime rakip firmanın sayfasındaysa sızıntı bildirir
- [x] Teklifin sahibi kendi teklifini görünce sızıntı saymaz
- [x] Kurum için ihale açıkken sızıntı, kapandıktan sonra normal sayar
