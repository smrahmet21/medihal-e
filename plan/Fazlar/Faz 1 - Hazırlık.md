# Faz 1 - Hazırlık

[[Ana Plan]] | Sonraki: [[Faz 2 - Test Dosyalarını Ayırma]]

## Görevler

- [x] Excel'de kaydın olduğunu kontrol et: proje adı, açıklama, repo linki.
- [x] Teslim tarihi: 3 Ocak 2027. Takvim [[Ana Plan]] notunda.
- [x] Sunum var, teslimle aynı gün: 3 Ocak 2027.
- [x] Maven'i kur ve PATH'e ekle.
- [x] Chrome'un kurulu olduğunu kontrol et, Selenium testleri için gerekli.
- [x] Ollama'yı kur, sonra `ollama pull qwen2.5:7b` çalıştır. Bilgisayar zorlanırsa daha küçük bir model indir ve adını `LLM_MODEL` ortam değişkenine yaz.
- [x] Testleri kendi bilgisayarında çalıştır:

```
mvn test
mvn test "-Dtest=*IT"
mvn test "-Dtest=*E2E"
mvn compile exec:java "-Dexec.mainClass=com.medihale.ajan.TestAjani"
```

**Ajan bu bilgisayarda yanıt alamazsa:** Ollama, ekran kartı sürücüsü eski olduğu için (546.17) çöküyor. Ya NVIDIA sürücüsünü güncelle ya da modeli yalnızca işlemciyle çalıştır. İşlemciyle ajan yaklaşık 16 dakika sürüyor:

1. Görev çubuğundaki Ollama simgesine sağ tıkla, Quit seç.
2. PowerShell'de `$env:OLLAMA_LLM_LIBRARY="cuda_v13"; ollama serve` yaz. Bu sürücü o kütüphaneyi desteklemediği için Ollama işlemciye geçer.
3. Ajanı başka bir pencerede çalıştır.

## Excel için hazır metin

- **Proje adı:** MEDİHAL-E
- **Açıklama:** Hastanelerin ihale açtığı, ilgili medikal firmaların bildirim alıp diğer firmaların göremediği kapalı teklifler verdiği ve geçmiş ihalelere göre teklif aralığı önerisi aldığı Java tabanlı web uygulaması. Her push'ta birim, entegrasyon, Selenium ve yapay zekâ ajanı testleri çalışır; hepsi geçerse uygulama yayına alınır.
- **Not:** Excel'e eski açıklamayı yazdıysan ve dosya hâlâ düzenlenebiliyorsa bununla değiştir.
- **Repo:** https://github.com/smrahmet21/medihal-e

## Bitti sayılır

Excel kaydı doğrulandı ve dört komut da kendi bilgisayarında başarıyla bitti.
