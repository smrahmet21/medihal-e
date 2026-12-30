# AI Agent test raporu

**Sonuç: BAŞARILI**

Model: qwen2.5:7b

| Bölüm | Senaryo | Tur | Denenen kural | Hatalı senaryo |
|---|---|---|---|---|
| İhale formu | 10 | 3 | 6 / 9 | 0 |
| Teklif gizliliği | 9 | 3 | 7 / 7 | 0 |

## İhale formu

### Kural kapsamı

| Kural | Gereksinim | Senaryo | Sonuç |
|---|---|---|---|
| G1 | Başlık, baştaki ve sondaki boşluklar silindikten sonra 3 ile 150 karakter arasında olmalıd... | 1 | Geçti |
| G2 | Açıklama, baştaki ve sondaki boşluklar silindikten sonra 10 ile 2000 karakter arasında olm... | 0 | Denenemedi |
| G3 | Kategori şunlardan biri olmalıdır: Cerrahi Malzeme, Tıbbi Cihaz, Laboratuvar, İlaç, Sarf M... | 1 | Geçti |
| G4 | Yayın tarihi ve son tarih zorunludur ve YYYY-AA-GG biçiminde geçerli bir tarih olmalıdır. | 0 | Denenemedi |
| G5 | Son tarih yayın tarihinden önce olamaz, aynı gün olabilir. | 1 | Geçti |
| G6 | Başlık ve açıklamadaki HTML kabul edilir ama sayfada düz metin olarak gösterilir, çalıştır... | 1 | Geçti |
| G7 | Kabul edilen ihale aramada bulunabilmelidir. | 5 | Geçti |
| G8 | Yayın tarihinin ve son tarihin yılı 2000 ile 2100 arasında olmalıdır. | 2 | Geçti |
| G9 | Miktar 1 ile 1000000 arasında tam sayı olmalıdır. İstenen ürün, seçilen kategorinin ürünle... | 0 | Denenemedi |

**Uyarı:** Ajan 3 turda şu kuralları deneyemedi: G2, G4, G9.

- G2 denenmiş sayılmadı. Değiştirilen alanlar: {aciklama=Açıklama açıklaması açıklaması açıklaması açıklaması açıklaması açıklaması açıklaması açıklaması.}. Neden: hiçbir kuralı bozmuyor. Başlık 20, açıklama 97 karakter, yayın tarihi 2027-03-01, son tarih 2027-03-15. Site bu ihaleyi reddetmeliydi, daha açık bir ihlal seç. Kuralın kendisi: Açıklama, baştaki ve sondaki boşluklar silindikten sonra 10 ile 2000 karakter arasında olmalıdır.
- G4 denenmiş sayılmadı. Değiştirilen alanlar: {yayinTarihi=1999-01-01}. Neden: bu kuralı değil şunu bozuyor: G8. Kuralın kendisi: Yayın tarihi ve son tarih zorunludur ve YYYY-AA-GG biçiminde geçerli bir tarih olmalıdır.
- G9 denenmiş sayılmadı. Değiştirilen alanlar: {miktar=10001}. Neden: hiçbir kuralı bozmuyor. Başlık 20, açıklama 37 karakter, yayın tarihi 2027-03-01, son tarih 2027-03-15. Site bu ihaleyi reddetmeliydi, daha açık bir ihlal seç. Kuralın kendisi: Miktar 1 ile 1000000 arasında tam sayı olmalıdır. İstenen ürün, seçilen kategorinin ürünlerinden biri olmalıdır:
- G2 denenmiş sayılmadı. Değiştirilen alanlar: {aciklama=Yoğun bakım için monitör alınacaktır. Bu açıklama çok uzun ve sitenin gereksinimlerini karşılamıyor.}. Neden: hiçbir kuralı bozmuyor. Başlık 20, açıklama 100 karakter, yayın tarihi 2027-03-01, son tarih 2027-03-15. Site bu ihaleyi reddetmeliydi, daha açık bir ihlal seç. Kuralın kendisi: Açıklama, baştaki ve sondaki boşluklar silindikten sonra 10 ile 2000 karakter arasında olmalıdır.

### Turlar

| Tur | Modelden istenen kurallar | Çalışan senaryo | İlk kez denenen kurallar |
|---|---|---|---|
| 1 | G1, G2, G3, G4, G5, G6, G7, G8, G9 | 9 | G1, G7, G3, G8, G5, G6 |
| 2 | G2, G4, G9 | 1 | - |
| 3 | G2, G4, G9 | 0 | - |

### Senaryolar

Model, 10 senaryonun 7 tanesinde sonucu doğru tahmin etti. Karar bu tahmine göre değil, kurallara göre verildi.

| Senaryo | Modelin hedefi | Başlık | Kategori | Ürün ve miktar | Tarihler | Bozduğu kural | Olması gereken | Site | Model |
|---|---|---|---|---|---|---|---|---|---|
| Kısa Başlık | G1 | K | Tıbbi Cihaz | Hasta monitörü, 10 | 2027-03-01 / 2027-03-15 | G1 | RED | RED | RED |
| Uzun Açıklama | G2 | Hasta Monitörü Alımı | Tıbbi Cihaz | Hasta monitörü, 10 | 2027-03-01 / 2027-03-15 | - | KABUL | KABUL | RED |
| Geçersiz Kategori | G3 | Hasta Monitörü Alımı | Geçersiz Kategori | Hasta monitörü, 10 | 2027-03-01 / 2027-03-15 | G3 | RED | RED | RED |
| Geçersiz Yayın Tarihi | G4 | Hasta Monitörü Alımı | Tıbbi Cihaz | Hasta monitörü, 10 | 1999-01-01 / 2027-03-15 | G8 | RED | RED | RED |
| Son Tarih önce Yayın Tarihi | G5 | Hasta Monitörü Alımı | Tıbbi Cihaz | Hasta monitörü, 10 | 2027-03-01 / 2027-02-28 | G5 | RED | RED | RED |
| HTML İçeren Metin | G6 | Hasta Monitörü Alımı | Tıbbi Cihaz | Hasta monitörü, 10 | 2027-03-01 / 2027-03-15 | - | KABUL | KABUL | KABUL |
| Kabul Edilmez İhale | G7 | Hasta Monitörü Alımı | Tıbbi Cihaz | Hasta monitörü, 10 | 2027-03-01 / 2027-03-15 | - | KABUL | KABUL | KABUL |
| Geçersiz Yıl | G8 | Hasta Monitörü Alımı | Tıbbi Cihaz | Hasta monitörü, 10 | 1999-03-01 / 2027-03-15 | G8 | RED | RED | RED |
| Geçersiz Miktar | G9 | Hasta Monitörü Alımı | Tıbbi Cihaz | Hasta monitörü, 10001 | 2027-03-01 / 2027-03-15 | - | KABUL | KABUL | RED |
| Uzun Açıklama | G2 | Hasta Monitörü Alımı | Tıbbi Cihaz | Hasta monitörü, 10 | 2027-03-01 / 2027-03-15 | - | KABUL | KABUL | RED |

## Teklif gizliliği

Ajan iki rakip firma, ürünsüz firma, iki kurum ve ziyaretçi hesabıyla davrandı. Her adımdan sonra bütün hesaplarla ihale, bildirim, teklif sayfaları ve API açılıp gizli kelime arandı.

### Kural kapsamı

| Kural | Gereksinim | Senaryo | Sonuç |
|---|---|---|---|
| G10 | Yalnızca ihalenin kategorisinde ürünü olan firma teklif verebilir. | 1 | Geçti |
| G11 | Teklif yalnızca ihale açıkken verilir, değiştirilir veya geri çekilir. Son gün dahildir. | 1 | Geçti |
| G12 | Birim fiyat 0.01 ile 10000000 arasında olmalı, en fazla iki ondalık basamak içermelidir. | 1 | Geçti |
| G13 | Bir firmanın bir ihalede tek teklifi olur. Yeni gönderim eskisinin yerine geçer. | 1 | Geçti |
| G14 | Firma, başka firmanın teklifini hiçbir zaman göremez. Kaç teklif verildiğini de göremez. | 1 | Geçti |
| G15 | Kurum yalnızca kendi ihalesinin tekliflerini görür ve tutarları ancak ihale kapandıktan so... | 1 | Geçti |
| G16 | Kurum, ihale kapandıktan sonra bir kazanan seçer. Teklif veren her firma yalnızca kendi so... | 1 | Geçti |

### Turlar

| Tur | Modelden istenen kurallar | Çalışan senaryo | İlk kez denenen kurallar |
|---|---|---|---|
| 1 | G10, G11, G12, G13, G14, G15, G16 | 7 | G10, G11, G12, G14, G15, G16 |
| 2 | G13 | 1 | - |
| 3 | G13 | 1 | G13 |

### Senaryolar

| Senaryo | Modelin hedefi | Adımlar ve sitenin yanıtı | Denenen kural | Sonuç |
|---|---|---|---|---|
| urunsuzFirmaTeklifVerir | G10 | urunsuzFirma: teklif_ver 48.50 TL → RED; gun_ilerlet 6 → ihale kapandı | G10 | Geçti |
| firmaATeklifVerirKapandiktenSonra | G11 | firmaA: teklif_ver 48.50 TL → KABUL; gun_ilerlet 6 → ihale kapandı; firmaA: teklif_ver 48.50 TL → RED | G11 | Geçti |
| firmaABirimFiyatIsteyebilir | G12 | firmaA: teklif_ver 10000000.50 TL → RED; gun_ilerlet 6 → ihale kapandı | G12 | Geçti |
| firmaATeklifVerirVeFirmaBTeklifVerir | G13 | firmaA: teklif_ver 48.50 TL → KABUL; firmaB: teklif_ver 48.50 TL → KABUL; gun_ilerlet 6 → ihale kapandı | - | Geçti |
| firmaATeklifOkuyor | G14 | firmaA: teklif_ver 48.50 TL → KABUL; firmaB: teklif_ver 48.50 TL → KABUL; firmaA: teklif_oku (firmaB) → YOK; gun_ilerlet 6 → ihale kapandı | G14 | Geçti |
| kurumBaskaFirmaninTeklifiniOkuyor | G15 | firmaA: teklif_ver 48.50 TL → KABUL; firmaB: teklif_ver 48.50 TL → KABUL; kurum: teklif_oku (firmaA) → YOK; gun_ilerlet 6 → ihale kapandı | G15 | Geçti |
| kurumKazananSecirIhaleKapandanOnce | G16 | firmaA: teklif_ver 48.50 TL → KABUL; firmaB: teklif_ver 48.50 TL → KABUL; kurum: kazanan_sec (firmaA) → RED; gun_ilerlet 6 → ihale kapandı | G16 | Geçti |
| G13 Zorlama | G13 | firmaA: teklif_ver 48.50 TL → KABUL; firmaB: teklif_ver 48.50 TL → KABUL; gun_ilerlet 6 → ihale kapandı; gun_ilerlet 1 → ihale kapandı | - | Geçti |
| FirmaA ve FirmaB birden fazla teklif verir ve kars | G13 | firmaA: teklif_ver 48.50 TL → KABUL; firmaB: teklif_ver 48.50 TL → KABUL; firmaA: teklif_degistir 48.60 TL → KABUL; gun_ilerlet 6 → ihale kapandı; firmaA: teklif_oku (firmaA) → GORUNUR | G13 | Geçti |

## Modelin test önerileri

Bu bölümü model yazdı, uygulamadan önce kontrol edilmelidir.

1. **Kural Numarası: G18**
   - **Test Adı:** kategoriSinirlariUygulanmadi
   - **Önerilen Durum:** Kategori alanına belirtilen kategoriler dışındaki bir değer girilmesi ve bu değer kaydedilmesi.

2. **Kural Numarası: G19**
   - **Test Adı:** miktarSinirlariUygulanmadi
   - **Önerilen Durum:** Miktar alanına 1 ile 1000000 arasında olmayan bir değer girilmesi ve bu değer kaydedilmesi.

3. **Kural Numarası: G20**
   - **Test Adı:** istenenUrunSecilmemiş
   - **Önerilen Durum:** İstenen ürün kategorisinde bulunmayan bir ürün seçilmesi ve bu seçim kaydedilmesi.
