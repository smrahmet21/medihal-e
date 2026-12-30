# Faz 4 - Teklif Aralığı

[[Ana Plan]] | Önceki: [[Faz 3 - Kapalı Teklif]] | Sonraki: [[Faz 5 - Eksik Testler]]

**Amaç:** Firma ihaleyi açtığında "Bu istek için ne kadar teklif vermeliyim?" sorusuna yanıt bulsun. Kural: G17, [[Teklif Kuralları]]

## Hesap

1. Aynı ürün için son 12 ayda kapanmış ihalelerin tekliflerini al.
2. Birim fiyatları küçükten büyüğe sırala.
3. Alt sınır %25, orta değer %50, üst sınır %75 sırasındaki fiyattır. Sıra = oran × teklif sayısı, küsurat yukarı yuvarlanır.
4. Her birini ihaledeki miktarla çarp.

**Örnek:** 5.000 çift cerrahi eldiven isteniyor. Geçmiş 7 teklifin birim fiyatları 40, 42, 45, 48, 50, 55 ve 60 TL.

| | Sıra | Birim fiyat | Toplam |
|---|---|---|---|
| Alt sınır | 2 | 42 TL | 210.000 TL |
| Orta | 4 | 48 TL | 240.000 TL |
| Üst sınır | 6 | 55 TL | 275.000 TL |

En düşük ve en yüksek fiyat yerine %25 ve %75 kullanılır, çünkü tek bir uç teklif aralığı bozmamalı.

## Görevler

- [x] `TeklifAraligi` sınıfını yaz: fiyat listesini ve miktarı alsın, üç değeri döndürsün. Veritabanına bağlı olmasın, böylece birim testi kolay olur.
- [x] Geçmiş fiyatları getiren sorguyu yaz. Açık ihalelerin teklifleri kesinlikle girmesin, yoksa firma rakibinin fiyatını aralıktan tahmin edebilir.
- [x] 5 teklif veya 3 farklı firma yoksa "Yeterli geçmiş veri yok" yaz, sayı gösterme.
- [x] İhale sayfasında aralığı, kaç geçmiş teklife dayandığını ve bunun bir öneri olduğunu göster. Firma veya ihale adı yazma.
- [x] Firma aralığın dışında fiyat yazarsa uyar ama teklifi engelleme.
- [x] `OrnekVeri` içine en az iki ürün için, üç farklı firmanın teklif verdiği kapanmış ihaleler ekle. Canlı sitenin veritabanı her yayında sıfırlandığı için aralık bu veri olmadan görünmez.
- [ ] İsteğe bağlı: [[Ek Fikirler]] içindeki kâr hesabı.

Hesabı dil modeline yaptırma. Fiyat önerisi her seferinde aynı ve açıklanabilir olmalı.

## Bitti sayılır

Örnekteki sayılar birim testinde aynen çıkıyor ve canlı sitede en az bir ihalede aralık görünüyor.
