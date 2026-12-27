package com.medihale;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Teklifi kimin görebileceğine burada karar verilir. Teklif okuyan her metot, isteyen kullanıcıyı alır. */
public class TeklifServisi {

    private final TeklifDeposu depo;
    private final IhaleServisi ihaleler;
    private final UrunDeposu urunler;
    private final BildirimServisi bildirimler;
    private final Clock saat;

    public TeklifServisi(Veritabani vt, IhaleServisi ihaleler, UrunDeposu urunler, BildirimServisi bildirimler,
                         Clock saat) {
        this.depo = new TeklifDeposu(vt);
        this.ihaleler = ihaleler;
        this.urunler = urunler;
        this.bildirimler = bildirimler;
        this.saat = saat;
    }

    public List<Urun> uygunUrunler(Kullanici firma, Ihale ihale) {
        return firma.rol() != Rol.FIRMA ? List.of() : urunler.firmaninUrunleri(firma.id()).stream()
                .filter(u -> u.kategori().equals(ihale.kategori())).toList();
    }

    public synchronized void ver(Kullanici firma, Ihale ihale, long urunId, BigDecimal birimFiyat, int teslimGunu,
                                 String aciklama) {
        acikOlmali(ihale);
        List<Urun> uygun = uygunUrunler(firma, ihale);
        if (uygun.isEmpty()) {
            throw new KuralHatasi("Teklif vermek için " + ihale.kategori() + " alanında ürününüz olmalı.");
        }
        if (uygun.stream().noneMatch(u -> u.id() == urunId)) {
            throw new KuralHatasi("Bu alandaki ürünlerinizden birini seçin.");
        }
        depo.kaydet(new Teklif(UUID.randomUUID(), ihale.id(), firma.id(), firma.ad(), urunId, "", birimFiyat,
                teslimGunu, aciklama, TeklifSonucu.BEKLIYOR));
    }

    public synchronized void geriCek(Kullanici firma, Ihale ihale) {
        acikOlmali(ihale);
        if (depo.sil(ihale.id(), firma.id()) == 0) {
            throw new KuralHatasi("Bu ihalede geri çekilecek teklifiniz yok.");
        }
    }

    public synchronized void kazananSec(Kullanici kurum, Ihale ihale, String teklifId) {
        if (!sahibi(kurum, ihale)) {
            throw new KuralHatasi("Yalnızca kendi ihalenizin kazananını seçebilirsiniz.");
        }
        if (ihale.durum(bugun()) != IhaleDurumu.KAPALI) {
            throw new KuralHatasi("Kazanan, son tarih geçtikten sonra seçilir.");
        }
        List<Teklif> teklifler = depo.ihalenin(ihale.id());
        if (teklifler.stream().anyMatch(t -> t.sonuc() != TeklifSonucu.BEKLIYOR)) {
            throw new KuralHatasi("Bu ihalenin kazananı zaten seçildi.");
        }
        Teklif kazanan = teklifler.stream().filter(t -> t.id().toString().equals(teklifId)).findFirst()
                .orElseThrow(() -> new KuralHatasi("Listeden bir teklif seçin."));
        depo.sonucla(ihale.id(), kazanan.id());
        for (Teklif t : teklifler) {
            bildirimler.ihaleSonucu(t.firmaId(), ihale, t.id().equals(kazanan.id()));
        }
    }

    /** Teklifi, sahibi her zaman; ihaleyi açan kurum ise yalnızca ihale kapandıktan sonra görür. */
    public Optional<Teklif> bul(Kullanici isteyen, UUID id) {
        return depo.bul(id).filter(t -> t.firmaId() == isteyen.id()
                || ihaleler.bul(t.ihaleId()).filter(i -> tutarlariGorebilir(isteyen, i)).isPresent());
    }

    public List<Teklif> firmaninTeklifleri(Kullanici firma) {
        return depo.firmanin(firma.id());
    }

    public Optional<Teklif> firmaninTeklifi(Kullanici firma, Ihale ihale) {
        return depo.firmanin(firma.id()).stream().filter(t -> t.ihaleId() == ihale.id()).findFirst();
    }

    public List<Teklif> gelenTeklifler(Kullanici isteyen, Ihale ihale) {
        return tutarlariGorebilir(isteyen, ihale) ? depo.ihalenin(ihale.id()) : List.of();
    }

    /** Sayıyı da yalnızca ihaleyi açan kurum görebilir. */
    public Optional<Integer> teklifSayisi(Kullanici isteyen, Ihale ihale) {
        return sahibi(isteyen, ihale) ? Optional.of(depo.ihalenin(ihale.id()).size()) : Optional.empty();
    }

    /**
     * Yalnızca son 12 ayda kapanmış ihalelere bakar. Açık ihalelerin teklifleri katılsaydı firma, rakibinin fiyatını
     * aralıktaki değişimden tahmin edebilirdi.
     */
    public Optional<TeklifAraligi> onerilenAralik(Kullanici firma, Ihale ihale) {
        if (uygunUrunler(firma, ihale).isEmpty()) {
            return Optional.empty();
        }
        return TeklifAraligi.hesapla(depo.gecmis(ihale.istenenUrun(), bugun().minusMonths(12), bugun().minusDays(1)));
    }

    public static boolean sahibi(Kullanici kullanici, Ihale ihale) {
        return kullanici.rol() == Rol.KURUM && kullanici.id() == ihale.kurumId();
    }

    private boolean tutarlariGorebilir(Kullanici isteyen, Ihale ihale) {
        return sahibi(isteyen, ihale) && ihale.durum(bugun()) == IhaleDurumu.KAPALI;
    }

    private void acikOlmali(Ihale ihale) {
        if (ihale.durum(bugun()) != IhaleDurumu.ACIK) {
            throw new KuralHatasi("Teklif yalnızca ihale açıkken verilebilir, değiştirilebilir veya geri çekilebilir.");
        }
    }

    private LocalDate bugun() {
        return LocalDate.now(saat);
    }
}
