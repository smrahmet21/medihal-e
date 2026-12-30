# Faz 3 - Kapalı Teklif

[[Ana Plan]] | Önceki: [[Faz 2 - Test Dosyalarını Ayırma]] | Sonraki: [[Faz 4 - Teklif Aralığı]]

Projenin ana özelliği. Kural numaraları (G9-G16): [[Teklif Kuralları]]

Her adımın testlerini aynı adımda yaz ve ayrı commit at. Test listeleri: [[Unit Test]], [[Integration Test]], [[E2E Test]]

## Adım 1: İhaleye istek alanları ekle (G9)

- [x] Her kategori için sabit bir ürün listesi hazırla. Örneğin Cerrahi Malzeme: cerrahi eldiven (çift), ameliyat önlüğü (adet), dikiş ipliği (kutu).
- [x] İhaleye istenen ürün, miktar ve teknik şartlar alanlarını ekle: `Ihale`, `ihale` tablosu, form ve ayrıntı sayfası. Birim ürün listesinden gelir.
- [x] G9'u `gereksinimler.md` dosyasına ekle.
- [x] İhale formunu kullanan her yeri güncelle: `OrnekVeri`, var olan testler, ajanın `Senaryo` ve `KuralHakemi` sınıfları ile istemi. Ajan güncellenmezse AI Agent aşaması kalır.
- [x] Bilgisayarında `data` klasörü yok, silmeye gerek kalmadı. İleride eski bir `data` klasörüyle açılırsa site hata verir, klasörü sil.

Ürün serbest metin değil liste olmalı. Yoksa "eldiven" ile "cerrahi eldiven" farklı ürün sayılır ve Faz 4'teki hesap çalışmaz.

**Bitti sayılır:** Kurum "cerrahi eldiven, 5.000 çift" isteyen bir ihale açabiliyor ve pipeline geçiyor.

## Adım 2: Tarihi testlerden yönetilebilir yap

- [x] `Sunucu` içindeki `LocalDate.now()` çağrılarını dışarıdan verilen bir `Clock` ile değiştir. Uygulama normal saati kullanır, testler günü ilerletebilir.

**Bitti sayılır:** Bir test, ihaleyi açıp günü ilerleterek kapalı duruma getirebiliyor.

## Adım 3: Teklif verme (G10-G13)

- [x] `teklif` tablosu: ihale, firma, teklif edilen ürün, birim fiyat, teslim süresi (gün), açıklama, sonuç. İhale ve firma birlikte benzersiz olsun.
- [x] `Teklif`, `TeklifDeposu` ve `TeklifServisi` sınıflarını yaz. Fiyat için `BigDecimal` kullan, `double` kullanma.
- [x] İhale sayfasına, teklif verebilen firma için "Teklif ver" formu ekle. Firma kendi ürünlerinden birini seçer, toplam tutar miktardan hesaplanır.
- [x] Firma teklifini son tarihe kadar değiştirebilsin ve geri çekebilsin.
- [x] "Tekliflerim" sayfası ekle.

**Bitti sayılır:** Bildirimden ihaleye giren firma teklif verip değiştirebiliyor.

## Adım 4: Gizlilik (G14, G15)

- [x] Sahiplik kontrolünü sayfada değil `TeklifServisi` içinde yap. Teklif okuyan her metot, isteyen kullanıcıyı parametre olarak alsın.
- [x] Başka firmanın teklif adresi 404 dönsün. 403 dönerse teklifin var olduğu anlaşılır.
- [x] Kurum, ihale açıkken yalnızca teklif sayısını görsün.
- [x] `/api/ihaleler` yanıtına teklif bilgisi veya sayısı ekleme.
- [x] Hata mesajlarına ve sunucu loglarına fiyat yazma.

**Bitti sayılır:** [[Integration Test]] içindeki gizlilik testleri geçiyor.

## Adım 5: Kapanış ve sonuç (G16)

- [x] İhale kapanınca kurum, teklifleri birim fiyata göre sıralı görsün.
- [x] Kurum kazananı seçsin. Seçim bir kez yapılır, değiştirilemez.
- [x] Teklif veren firmalara "kazandınız" veya "kazanamadınız" bildirimi gitsin. Kaybedene kazananın adı ve fiyatı yazılmasın.

**Bitti sayılır:** İki firma ve bir kurumla bütün akış baştan sona çalışıyor.
