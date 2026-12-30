# AI Agent Tasarımı

Görevler: [[Faz 6 - AI Agent]]. Ajanın kendi testleri: [[AI Agent Test]]

## Çalışma şekli

1. Ajan `gereksinimler.md`, `teklif-gereksinimleri.md` dosyalarını ve var olan test adlarını okur.
2. Model (Ollama, qwen2.5:7b) istenen her kural için bir senaryo yazar. JSON şeması yüzünden kural atlayamaz, var olmayan hesap veya işlem yazamaz.
3. Ajan siteyi başlatır ve senaryoları dener: önce ihale formunda, sonra kapalı teklifte.
4. `KuralHakemi` ve `TeklifHakemi` sonucu gereksinimlerle karşılaştırır, hangi kuralın gerçekten denendiğini hesaplar.
5. Denenmeyen kural varsa ajan nedenini modele yazar ve yeni senaryo ister. En fazla 3 tur döner.
6. Rapor `target/ajan-raporu.md` dosyasına, özeti ve bulunan hatalar pipeline sayfasına yazılır. Hata varsa pipeline durur.

```mermaid
flowchart TD
    A[Gereksinimleri ve test adlarını oku] --> B[Model senaryo üretir]
    B --> C[Senaryolar sitede çalıştırılır]
    C --> D[KuralHakemi karar verir]
    D --> E{Denenmemiş kural var mı?}
    E -- Evet, en fazla 3 tur --> F[Eksik kuralları modele bildir]
    F --> B
    E -- Hayır --> G[Sonuçları ve logları analiz et]
    G --> H[Raporu yaz]
    H --> I{Hata var mı?}
    I -- Evet --> J[Pipeline durur]
    I -- Hayır --> K[Deploy]
```

Asıl fark geri dönüş okudur. Ajan sonucuna bakar, neyin eksik kaldığını görür ve yeni senaryo ister. Bu döngü onu tek seferlik bir model çağrısından ayırır.

## Teklif gizliliği denemesi

Ajan ikinci olarak kapalı teklifi dener. Burada tek form göndermez, birden çok kullanıcı gibi davranır:

| Hesap | Rolü |
|---|---|
| Firma A | Teklif verir, teklifinde gizli bir kelime vardır |
| Firma B | Rakiptir, A'nın teklifini görmeye çalışır |
| Ürünsüz firma | O kategoride ürünü yokken teklif vermeye çalışır |
| Kurum | Son tarihten önce teklifin içeriğini görmeye çalışır |
| Başka kurum | Kendisinin olmayan ihalenin tekliflerini görmeye çalışır |
| Ziyaretçi | Giriş yapmadan teklife ulaşmaya çalışır |

Denenecek adımları model kurar. Her adımdan sonra kod bütün hesaplarla ihale, bildirim, teklif sayfalarını ve API'yi açıp gizli kelimeyi arar.

## Kim neye karar verir?

| İş | Kim yapar? | Neden? |
|---|---|---|
| Senaryo üretmek | Model | Farklı ve beklenmedik veri bulabilir |
| Geçti/kaldı kararı | `KuralHakemi` | Aynı girdiye hep aynı kararı verir |
| Teklifin sızıp sızmadığı | `TeklifHakemi` | Gizli kelime sayfada ya vardır ya yoktur |
| Hangi kuralın denendiği | `KuralHakemi` | Model kural numarasını yanlış yazabilir |
| Hatanın olası nedeni | Model | Log ve sonucu birlikte yorumlar |
| Rapordaki sayılar | Kod | Model sayıları yanlış aktarabilir |

## Sınırlar

- Model karakter saymada güvenilir değildir. 150 ve 2000 karakter gibi kesin sınırları [[Unit Test]] dener, ajan denemez.
- Modelin çıktısı her çalıştırmada değişir. 30 Aralık'taki son iki çalışmada 16 kuraldan 14'ünü ve 13'ünü deneyebildi. Deneyemediği kuralı ve nedenini rapora yazar.
- En az 5 ihale ve 3 teklif kuralını deneyemezse aşama kalır. Böylece saçmalayan bir model "hata yok" diyemez.
- Küçük model uzun senaryolarda hata yapabilir. Bir senaryo en fazla 6 adımdır.
