# MEDİHAL-E

Canlı site: https://medihal-e.onrender.com

Medikal ihalelerin duyurulduğu, firmaların kendilerini ve ürünlerini tanıtabildiği Java tabanlı bir web uygulaması. Yazılım Doğrulama ve Geçerleme dersi projesidir.

## Özellikler

- Kurumlar ihale ekler; ziyaretçiler ihaleleri arar, kategoriye ve duruma göre süzer.
- Firmalar kendi sayfalarını oluşturur ve ürünlerini ekler.
- Firma, ürünü bulunan bir kategoride yeni ihale açılınca site içi bildirim alır.

## Pipeline

Code Commit -> Unit Test -> Integration Test -> E2E Test -> AI Agent Test -> Deploy

Her push'ta `.github/workflows/ci.yml` çalışır. Bir aşama başarısız olursa sonraki aşamalar başlamaz.

| Aşama | Araç | Ne doğrulanır? |
|---|---|---|
| Unit Test | JUnit 5 | İhale kuralları, arama, şifre özeti, HTML kaçışı |
| Integration Test | JUnit 5, H2, HttpClient | Veritabanı, API, oturum ve yetki |
| E2E Test | Selenium, Chrome | Arama, üyelik, ihale açma, bildirim, hatalı giriş |
| AI Agent Test | Ollama, qwen2.5:7b | Modelin gereksinimlerden ürettiği senaryolar |
| Deploy | Docker, GitHub Packages, Render | İmajın çalıştığı ve doğru sürümün yayında olduğu |

## AI Agent nasıl çalışır?

1. `gereksinimler.md` dosyasını ve var olan test adlarını okur.
2. Dil modelinden JSON biçiminde yeni test senaryoları ister.
3. Senaryoları çalışan sitede dener.
4. Sonuçları `KuralHakemi` sınıfındaki gereksinim kurallarıyla karşılaştırır. Geçti/kaldı kararını model değil bu sınıf verir; böylece modelin yanlış tahmini pipeline'ı bozmaz.
5. Sonuç tablosunu kendisi yazar. Hata varsa modele olası nedenini, her durumda da yeni test önerilerini sorar. Rapor `target/ajan-raporu.md` dosyasındadır.

## Bilgisayarda çalıştırma

Java 17 veya üstü ve Maven gerekir.

    mvn compile exec:java            siteyi http://localhost:8080 adresinde açar
    mvn test                         birim testleri
    mvn test "-Dtest=*IT"            entegrasyon testleri
    mvn test "-Dtest=*E2E"           Selenium testleri (Chrome gerekir)

Ajan için Ollama kurulu olmalıdır:

    ollama pull qwen2.5:7b
    mvn compile exec:java "-Dexec.mainClass=com.medihale.ajan.TestAjani"

## Canlı yayın

Render'da bu repoya bağlı, Docker kullanan bir Web Service açılır ve otomatik deploy kapatılır. Sonra GitHub'da Settings > Secrets and variables > Actions altına şunlar eklenir:

- Secret `RENDER_DEPLOY_HOOK`: Render servisinin deploy hook adresi
- Variable `SITE_URL`: sitenin adresi, sonunda eğik çizgi olmadan

Bunlar yokken pipeline imajı oluşturur, test eder ve GitHub Packages'a gönderir; canlı site adımını atlar. Veritabanı uygulamanın diskindedir, Render'ın ücretsiz planında site uyuduğunda, yeniden başladığında ve her yeni yayında örnek verilere döner.
