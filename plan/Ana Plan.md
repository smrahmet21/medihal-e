# MEDİHAL-E Ana Plan

**Projenin amacı:** Hastane ihale açar ve ne istediğini yazar. O alanda ürünü olan medikal firmalar bildirim alır. Her firma kapalı teklif verir, diğer firmalar bu teklifi göremez. Sistem, istenen ürün ve miktara göre firmaya uygun bir teklif aralığı önerir.

- Ödevin istedikleri: [[Ödev Gereksinimleri]]
- Teklif sisteminin kuralları: [[Teklif Kuralları]]
- Sonradan eklenebilecekler: [[Ek Fikirler]]
- Repo: https://github.com/smrahmet21/medihal-e
- Canlı site: https://medihal-e.onrender.com

## Şu anki durum (30 Aralık 2026)

**Uygulama**

| Özellik | Durum |
|---|---|
| Kurum ihale açar, ilgili firma bildirim alır | Var |
| İhalede istenen ürün ve miktar ayrı alan olarak | Var |
| Kapalı teklif verme ve kazanan seçme | Var |
| Teklif aralığı önerisi | Var |

**Pipeline:** Beş aşama da çalışıyor.

| Aşama | Not |
|---|---|
| Unit Test, 39 test ve ajanın kendi 29 testi | [[Unit Test]] |
| Integration Test, 42 test | [[Integration Test]] |
| E2E Test, 8 test | [[E2E Test]] |
| AI Agent Test | [[AI Agent Test]], [[AI Agent Tasarımı]] |
| Deploy | [[Faz 7 - Pipeline ve Deploy]] |

## Takvim

**Teslim ve sunum: 3 Ocak 2027 Pazar**

| Gün | İş |
|---|---|
| 28 Aralık Pazartesi | Faz 1 ve Faz 2 |
| 29 Aralık Salı | Faz 3, kapalı teklif |
| 30 Aralık Çarşamba | Faz 4, teklif aralığı |
| 31 Aralık Perşembe | Faz 6, Adım 1-4 |
| 1 Ocak Cuma | Faz 6, Adım 5-7 |
| 2 Ocak Cumartesi | Faz 7, Faz 8 ve sunum provası, zaman kalırsa Faz 5 |
| 3 Ocak Pazar | Son kontrol, teslim ve sunum, yeni özellik yok |

Faz 5 ilk atlanacak iş olduğu için takvimde sona alındı.

## Fazlar

Takvimdeki sırayla ilerle. Bir fazın "Bitti sayılır" koşulu sağlanmadan sonrakine geçme.

- [x] [[Faz 1 - Hazırlık]]: Excel kaydı ve bilgisayarın hazırlanması
- [x] [[Faz 2 - Test Dosyalarını Ayırma]]: her test türü kendi klasörüne
- [x] [[Faz 3 - Kapalı Teklif]]: **projenin ana özelliği**
- [x] [[Faz 4 - Teklif Aralığı]]: firmaya fiyat önerisi
- [x] [[Faz 5 - Eksik Testler]]: eski özelliklerin açıkta kalan testleri
- [x] [[Faz 6 - AI Agent]]: **hocanın en çok önem verdiği bölüm**
- [x] [[Faz 7 - Pipeline ve Deploy]]: raporları görünür yap
- [ ] [[Faz 8 - Rapor ve Sunum]]: README ve görüntüler hazır, sunum provası kaldı

Zaman azalırsa Faz 5'i ve isteğe bağlı görevleri atla. Faz 3, Faz 4 ve Faz 6'dan kısma.
