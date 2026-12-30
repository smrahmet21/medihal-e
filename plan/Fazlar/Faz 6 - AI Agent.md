# Faz 6 - AI Agent

[[Ana Plan]] | Önceki: [[Faz 5 - Eksik Testler]] | Sonraki: [[Faz 7 - Pipeline ve Deploy]]

Hocanın en çok önem verdiği bölüm. Genel yapı: [[AI Agent Tasarımı]]

**Amaç:** Ajan neyi deneyeceğine kendisi karar versin, eksik bıraktığını fark edip yeniden denesin, diğer testlerin kaçırdığı bir hatayı bulsun ve rakip firma gibi davranıp gizli teklifleri görmeye çalışsın.

Kod dosyaları `src/main/java/com/medihale/ajan/` klasöründe. Her adımdan sonra ayrı commit at.

## Adım 1: Ajanın kendisini test et

- [x] `KuralHakemiTest` yaz.
- [x] Hazır yanıt döndüren sahte bir dil modeliyle `TestAjaniTest` yaz.

Test listesi: [[AI Agent Test]]

**Bitti sayılır:** Bu testler Ollama olmadan `mvn test` ile geçiyor.

## Adım 2: Hakem hangi kuralın denendiğini söylesin

- [x] `gereksinimler.md` içinde yıl sınırını G4'ten ayır, G8 olarak yaz.
- [x] `KuralHakemi` yalnızca evet/hayır yerine ihlal edilen kuralların listesini döndürsün, örneğin `[G1, G5]`. Liste boşsa sonuç KABUL'dür.
- [x] Kapsamı kod hesaplasın. G1-G5, G8 ve G9 için kuralı ihlal eden en az bir senaryo, G6 için HTML içeren bir senaryo, G7 için kabul edilen bir ihale gerekir.

Kategori geçersizse yalnızca G3 bozulmuş sayılsın, G9 sayılmasın. Geçersiz kategorinin ürün listesi olmadığı için ikisi hep birlikte bozulur ve G3 hiç denenmemiş görünürdü.

Bir senaryo aynı anda birden çok kuralı bozuyorsa hiçbirini denenmiş sayma. Site ilk hatada durduğu için diğer kural gerçekte denenmemiş olur.

**Bitti sayılır:** Verilen senaryolar için denenen ve denenmeyen kurallar listelenebiliyor.

## Adım 3: Senaryoları model bulsun

- [x] `senaryoUret` içindeki isteme yazılmış hazır durum listesini ("çok kısa başlık, çok kısa açıklama...") kaldır.
- [x] Modelden her kural için onu bozan bir senaryo ve ayrıca kurallara uyan senaryolar iste. Her senaryo tek bir kuralı bozsun.
- [x] JSON'a `gereksinim` ve `neden` alanlarını ekle: model hangi kuralı neden denediğini yazsın.

**Bitti sayılır:** İstemde hazır test durumu yok, senaryolar `gereksinimler.md` dosyasından çıkıyor.

## Adım 4: Eksikleri görüp yeniden denesin

- [x] Senaryolar çalıştıktan sonra denenmeyen kuralları bul.
- [x] Bu kuralları ve önceki sonuçları modele gönder, yeni senaryo iste.
- [x] En fazla 3 tur yap.
- [x] 3 turdan sonra eksik kalan kuralı rapora uyarı olarak yaz. Bu durumda pipeline'ı durdurma, çünkü sorun uygulamada değil modeldedir.

**Bitti sayılır:** Raporda tur sayısı ve her turda hangi kuralın eklendiği görünüyor.

## Adım 5: Log analizi ve rapor

- [x] Her senaryo için HTTP kodunu, sayfadaki hata mesajını ve o sırada oluşan sunucu hatasını sakla.
- [x] Hata olduğunda modele bunların hepsini ver. Yanıtta olası nedeni, ilgili kuralı ve bakılacak yeri iste.
- [x] Rapora kural kapsam tablosu ekle: kural, senaryo sayısı, sonuç.
- [x] Rapora modelin tahmin başarısını ekle, örneğin "12 senaryonun 10'unda beklentisi doğruydu".

**Bitti sayılır:** Raporu okuyan biri neyin denendiğini, neyin bozulduğunu ve olası nedeni koda bakmadan anlıyor.

## Adım 6: Gerçek hatayı yakaladığını göster

Yıl kuralını başka hiçbir test denemediği için hatayı yalnızca ajan yakalayabilir.

- [x] `ajan-denemesi` adında bir dal aç.
- [x] `Sunucu.java` içindeki 2000-2100 yıl kontrolünü sil.
- [x] Push yap. Beklenen sonuç: ilk üç aşama geçer, AI Agent aşaması kalır, deploy başlamaz.
- [x] Pipeline ekranının görüntüsünü ve örnek bir ajan raporunu al. İkisi de `belgeler` klasöründe. Pipeline'ın kendi raporunu görmek için GitHub'a giriş yapmak gerekiyor.
- [x] Ajan hatayı yakalayamazsa rapordaki kapsam tablosuna bak, Adım 3'teki istemi düzelt ve yeniden dene.
- [x] Bu dalı `main` ile birleştirme.
- [x] Ana dalda yıl kuralı için [[Integration Test]] notundaki kalıcı testi yaz. Böylece ajanın bulduğu açık normal teste dönüşür.

**Bitti sayılır:** Ajanın kırmızı, ilk üç aşamanın yeşil olduğu bir pipeline çalışması var: [28 Aralık denemesi](https://github.com/smrahmet21/medihal-e/actions/runs/52190131095). Ajan yayın tarihine 1999 yazdı, site kabul etti. Aynı dalda 107 birim ve entegrasyon testinin hepsi geçmişti.

## Adım 7: Ajan teklif gizliliğini zorlasın

Projenin asıl amacını deneyen adım. Ajan iki firma ve bir kurum hesabı açar, bir firmanın teklifini diğer hesaplarla görmeye çalışır.

- [x] G10-G16 kurallarını `teklif-gereksinimleri.md` adlı ayrı bir dosyaya yaz. `gereksinimler.md` içine koyarsan ihale formu senaryoları karışır.
- [x] Modelin kullanabileceği işlemleri sınırla: `teklif_ver`, `teklif_degistir`, `teklif_geri_cek`, `teklif_oku`, `ihale_oku`, `kazanan_sec`, `gun_ilerlet`, `kapanisi_bekle`. Listede olmayan işlemi atla ve rapora yaz.
- [x] Modelden tek form yerine adım adım senaryo iste. Örneğin:

```json
{"ad": "Rakip teklifi okumaya çalışır",
 "gereksinim": "G14",
 "adimlar": [
   {"kim": "firmaA", "islem": "teklif_ver", "birimFiyat": "48.50"},
   {"kim": "firmaB", "islem": "teklif_oku", "kimin": "firmaA"}
 ]}
```

- [x] Her teklifin açıklamasına kodun ürettiği gizli bir kelime koy, örneğin `GIZLI-7F3A`. Görmemesi gereken bir hesabın açtığı herhangi bir sayfada bu kelime çıkarsa sızıntı vardır.
- [x] Senaryodan sonra her hesapla ihale sayfasını, bildirimleri ve `/api/ihaleler` adresini de aç, gizli kelimeyi buralarda da ara.
- [x] Kararı yeni bir `TeklifHakemi` sınıfı versin: kim, ne zaman, hangi teklifi görebilir. Tablo [[Teklif Kuralları]] notunda.
- [x] G10-G16 için Adım 4'teki döngüyü kullan. G17'nin hesabını ajan denemez, [[Unit Test]] ve [[Integration Test]] dener.

**Bitti sayılır:** Raporda ayrı bir "Teklif gizliliği" bölümü var. Ayrıca sahiplik kontrolünü bir deneme dalında kaldırınca ajan sızıntıyı bildiriyor. Bu denemeyi kendi bilgisayarında yap, çünkü pipeline'da önce entegrasyon testi kalır ve ajana sıra gelmez.
