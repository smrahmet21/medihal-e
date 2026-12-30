# Teklif Kuralları

Uygulama: [[Faz 3 - Kapalı Teklif]] ve [[Faz 4 - Teklif Aralığı]]. Ana sayfa: [[Ana Plan]]

## Akış

```mermaid
flowchart TD
    A[Kurum ihaleyi ve isteklerini yazar] --> B[O kategoride ürünü olan firmalar bildirim alır]
    B --> C[Firma isteği ve önerilen aralığı görür]
    C --> D[Firma kapalı teklif verir]
    D --> E{Son tarih geçti mi?}
    E -- Hayır --> F[Firma teklifini değiştirebilir, kurum yalnızca teklif sayısını görür]
    F --> E
    E -- Evet --> G[Kurum bütün teklifleri görür]
    G --> H[Kurum kazananı seçer]
    H --> I[Her firma yalnızca kendi sonucunu öğrenir]
```

## Kurallar

G1-G7 `gereksinimler.md` dosyasında zaten var. G8, [[Faz 6 - AI Agent]] içinde G4'ten ayrılacak.

- **G9:** İstenen ürün, seçilen kategorinin ürün listesinden olmalıdır. Miktar 1 ile 1.000.000 arasında tam sayı olmalıdır.
- **G10:** Yalnızca o kategoride ürünü olan firma teklif verebilir.
- **G11:** Teklif yalnızca ihale açıkken verilir, değiştirilir veya geri çekilir. Yayın günü ve son gün dahildir.
- **G12:** Birim fiyat 0,01 ile 10.000.000 TL arasında olmalı, en fazla iki ondalık basamak içermelidir.
- **G13:** Bir firmanın bir ihalede tek teklifi olur. Yeni gönderim eskisinin yerine geçer.
- **G14:** Firma, başka firmanın teklifini hiçbir zaman göremez. Kaç teklif verildiğini de göremez.
- **G15:** Kurum yalnızca kendi ihalesinin tekliflerini görür. Son tarih geçene kadar tutarları değil, yalnızca teklif sayısını görür.
- **G16:** Kurum, ihale kapandıktan sonra bir kazanan seçer. Teklif veren her firma yalnızca kendi sonucunu öğrenir.
- **G17:** Önerilen aralık yalnızca kapanmış ihalelerin tekliflerinden hesaplanır. En az 5 teklif ve 3 farklı firma yoksa aralık gösterilmez.

## Kim neyi görür?

| Bilgi | Teklifi veren firma | Diğer firmalar | İhaleyi açan kurum | Diğer kurumlar ve ziyaretçi |
|---|---|---|---|---|
| İhale ve istekler | Evet | Evet | Evet | Evet |
| Teklif, ihale açıkken | Evet | Hayır | Yalnızca sayısı | Hayır |
| Teklif, ihale kapandıktan sonra | Evet | Hayır | Evet | Hayır |
| Sonuç | Kendi sonucu | Teklif verdiyse kendi sonucu | Evet | Hayır |
| Önerilen aralık | Evet | Kategoride ürünü varsa | Hayır | Hayır |

## Alınan kararlar

28 Aralık 2026'da kesinleşti. Faz 3 bunlara göre yapılacak.

- İhale ilanını herkes görür, gizli olan yalnızca tekliflerdir.
- Kurum da son tarihten önce tutarları göremez. Böylece kurum bir firmaya rakibinin fiyatını söyleyemez.
- Kaybeden firma kazananın fiyatını öğrenmez.
- Bir ihalede tek ürün türü istenir. Çok ürünlü ihale [[Ek Fikirler]] notunda.
