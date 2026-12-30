# MEDİHAL-E

Canlı site: https://medihal-e.onrender.com (uzun süre girilmediyse ilk açılış yarım dakika sürebilir)

Hastanelerin ihale açtığı, medikal firmaların kapalı teklif verdiği Java tabanlı bir web uygulaması. Firmalar birbirinin teklifini göremez, geçmiş ihalelere göre hesaplanan bir teklif aralığı önerisi alır. Yazılım Doğrulama ve Geçerleme dersi projesidir.

## Özellikler

- **İhale:** Kurum istediği ürünü, miktarı ve tarihleri yazarak ihale açar. Ziyaretçiler ihaleleri arar, kategoriye ve duruma göre süzer.
- **Bildirim:** O kategoride ürünü olan firmalar yeni ihaleyi site içi bildirimle öğrenir.
- **Kapalı teklif:** Firma son güne kadar teklif verir, değiştirir veya geri çeker. Kurum ihale kapandıktan sonra kazananı seçer.
- **Teklif aralığı:** Firma, istenen ürün ve miktar için alt sınır, orta değer ve üst sınır görür. Hesapta yalnızca son 12 ayda kapanan ihaleler kullanılır.

| Bilgi | Teklifi veren firma | Diğer firmalar | İhaleyi açan kurum | Diğerleri |
|---|---|---|---|---|
| Teklif, ihale açıkken | Görür | Göremez | Yalnızca sayısını görür | Göremez |
| Teklif, ihale kapanınca | Görür | Göremez | Görür | Göremez |
| Sonuç | Kendi sonucunu görür | Teklif verdiyse kendi sonucunu görür | Görür | Göremez |

![Ana sayfa](belgeler/ana-sayfa.png)

Firma teklif verirken önerilen aralığı görür:

![Firmanın gördüğü teklif aralığı önerisi](belgeler/teklif-araligi.png)

İhale açıkken kurum yalnızca teklif sayısını görür:

![Kurumun ihale açıkken gördüğü sayfa](belgeler/kurum-acikken.png)

## Pipeline

Code Commit -> Unit Test -> Integration Test -> E2E Test -> AI Agent Test -> Deploy

Her push'ta `.github/workflows/ci.yml` çalışır. Bir aşama kalırsa sonrakiler başlamaz ve proje yayına çıkmaz. Deploy yalnızca `main` dalında yapılır.

| Aşama | Araç | Test | Ne doğrulanır? |
|---|---|---|---|
| Unit Test | JUnit 5 | 68 | İhale, ürün ve teklif kuralları, teklif aralığı hesabı, şifre özeti; 29'u ajanın kendi testi |
| Integration Test | JUnit 5, H2, HttpClient | 46 | Veritabanı, API, oturum, yetki, teklif gizliliği ve ürün fotoğrafları |
| E2E Test | Selenium, Chrome | 8 | Üyelik, ihale açma, bildirim, iki firmanın kapalı teklifi, kazanan seçimi |
| AI Agent Test | Ollama, qwen2.5:7b | Değişir | Modelin gereksinimlerden ürettiği senaryolar |
| Deploy | Docker, GitHub Packages, Render | | İmajın çalıştığı ve doğru sürümün yayında olduğu |

Her aşamanın sonucu GitHub Actions sayfasında dosya indirmeden görünür. Kalan testin adı ve nedeni de orada yazar. E2E testi kalırsa o anki ekran görüntüsü rapora eklenir.

![Beş aşaması da geçen pipeline](belgeler/pipeline-gecti.png)

Birim testi kalınca pipeline orada durur ([27 Aralık denemesi](https://github.com/smrahmet21/medihal-e/actions/runs/52158430871)):

![Birim testinde duran pipeline](belgeler/pipeline-birim-kaldi.png)

### Kod kapsamı

Testlerin kodun ne kadarını çalıştırdığını JaCoCo ölçer. Her aşama ölçümü bir sonrakine aktarır, E2E aşamasının sonunda üç test türünün toplam kapsamı çıkar. 30 Aralık 2026 ölçümü:

| Çalışan testler | Satır | Dal |
|---|---|---|
| Birim | %78,7 | %69,5 |
| Birim + entegrasyon | %85,9 | %78,4 |
| Birim + entegrasyon + E2E | %90,7 | %80,8 |

Sonuçlar her aşamanın özetinde görünür. Satır satır rapor `kod-kapsami-raporu` adıyla pipeline sayfasından indirilir. AI Agent aşamasında çalışan senaryolar bu ölçüme girmez.

## AI Agent

Ajan, gereksinimleri okuyup ne deneyeceğine kendisi karar verir, siteyi dener, neyi atladığını görüp yeniden dener ve sonucu raporlar.

```mermaid
flowchart TD
    A[Gereksinimleri oku] --> B[Model her kural için senaryo yazar]
    B --> C[Senaryolar çalışan sitede denenir]
    C --> D[Hakem sınıfları karar verir]
    D --> E{Denenmemiş kural var mı?}
    E -- Evet, en fazla 3 tur --> F[Nedeni modele bildirilir]
    F --> B
    E -- Hayır --> G[Rapor yazılır]
    G --> H{Hata var mı?}
    H -- Evet --> I[Pipeline durur]
    H -- Hayır --> J[Deploy]
```

İki bölümü dener:

- **İhale formu** (`gereksinimler.md`, G1-G9): kuralları tek tek bozan ihaleler gönderir.
- **Teklif gizliliği** (`teklif-gereksinimleri.md`, G10-G16): rakip firma, başka kurum ve ziyaretçi gibi davranıp gizli teklifi görmeye çalışır. Kod her teklife gizli bir kelime koyar ve her adımdan sonra bütün hesapların sayfalarında arar.

**Kararı model vermez.** Model yalnızca senaryo yazar ve hatanın olası nedenini yorumlar. Geçti/kaldı kararını ve hangi kuralın denendiğini `KuralHakemi` ve `TeklifHakemi` sınıfları belirler. Model yanlış tahmin ederse pipeline bozulmaz.

**Gerçek bir hatayı yakaladı.** `ajan-denemesi` dalında 2000-2100 yıl kontrolü bilerek silindi. İlk üç aşama geçti, ajan 1999 yılını deneyip hatayı buldu ve deploy başlamadı ([pipeline](https://github.com/smrahmet21/medihal-e/actions/runs/52190131095)). Bu açık sonradan kalıcı bir entegrasyon testiyle kapatıldı.

![Ajanın bulduğu hatada duran pipeline](belgeler/pipeline-ajan-hata.png)

**Sınırları:** Model her çalıştırmada farklı senaryo yazar. 30 Aralık'taki son çalışmalarda 16 kuralın en az 10'unu, en iyi çalışmada hepsini deneyebildi. Deneyemediği kuralı ve nedenini rapora uyarı olarak yazar. En az 5 ihale ve 3 teklif kuralını deneyemezse aşama kalır.

Örnek rapor: [belgeler/ornek-ajan-raporu.md](belgeler/ornek-ajan-raporu.md). 30 Aralık'ta pipeline dışında, yerel bilgisayarda alındı ve 16 kuraldan 13'ünü denedi.

## Klasörler

    src/main/java/com/medihale/          web uygulaması
    src/main/java/com/medihale/ajan/     AI Agent
    src/test/java/com/medihale/
        birim/                           birim testleri (*Test)
        ajan/                            ajanın kendi testleri (*Test), model gerektirmez
        entegrasyon/                     entegrasyon testleri (*IT)
        e2e/                             Selenium testleri (*E2E)
    gereksinimler.md                     ihale formu kuralları, G1-G9
    teklif-gereksinimleri.md             kapalı teklif kuralları, G10-G16
    belgeler/                            ekran görüntüleri, örnek ajan raporu, fotoğraf kaynakları

## Bilgisayarda çalıştırma

Java 17 veya üstü ve Maven gerekir.

    mvn compile exec:java            siteyi http://localhost:8080 adresinde açar
    mvn test                         birim testleri
    mvn test "-Dtest=*IT"            entegrasyon testleri
    mvn test "-Dtest=*E2E"           Selenium testleri (Chrome gerekir)

Her test komutundan sonra kod kapsamı raporu `target/site/jacoco/index.html` dosyasında oluşur. Üst üste çalıştırılan testlerin kapsamı birikir, sıfırlamak için `mvn clean` kullanılır.

Ajan için Ollama kurulu olmalıdır:

    ollama pull qwen2.5:7b
    mvn compile exec:java "-Dexec.mainClass=com.medihale.ajan.TestAjani"

Rapor `target/ajan-raporu.md` dosyasına yazılır. Ekran kartı olmayan bilgisayarda ajan 15-20 dakika sürebilir.

## Canlı yayın

Render'da bu repoya bağlı, Docker kullanan bir Web Service açılır ve otomatik deploy kapatılır. Sonra GitHub'da Settings > Secrets and variables > Actions altına şunlar eklenir:

- Secret `RENDER_DEPLOY_HOOK`: Render servisinin deploy hook adresi
- Variable `SITE_URL`: sitenin adresi, sonunda eğik çizgi olmadan

Bunlar yokken pipeline imajı oluşturur, test eder ve GitHub Packages'a gönderir; canlı site adımını atlar. Veritabanı uygulamanın diskindedir. Render'ın ücretsiz planında site uyuduğunda, yeniden başladığında ve her yeni yayında örnek verilere döner.
