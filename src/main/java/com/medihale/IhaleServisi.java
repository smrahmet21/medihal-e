package com.medihale;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;

public class IhaleServisi {

    private static final Locale TURKCE = Locale.forLanguageTag("tr");

    private final IhaleDeposu depo;
    private final Consumer<Ihale> bildirici;

    public IhaleServisi(IhaleDeposu depo, Consumer<Ihale> bildirici) {
        this.depo = depo;
        this.bildirici = bildirici;
    }

    public long ekle(Ihale ihale) {
        long id = depo.ekle(ihale);
        bildirici.accept(new Ihale(id, ihale.kurumId(), ihale.kurum(), ihale.baslik(), ihale.kategori(),
                ihale.istenenUrun(), ihale.miktar(), ihale.sartlar(), ihale.aciklama(), ihale.yayinTarihi(),
                ihale.sonTarih()));
        return id;
    }

    public Optional<Ihale> bul(long id) {
        return depo.bul(id);
    }

    public List<Ihale> ara(String kelime, String kategori, IhaleDurumu durum, LocalDate bugun) {
        String aranan = kucult(kelime);
        return depo.hepsi().stream()
                .filter(i -> kucult(i.baslik() + " " + i.kurum() + " " + i.istenenUrun() + " " + i.aciklama())
                        .contains(aranan))
                .filter(i -> kategori == null || kategori.isEmpty() || i.kategori().equals(kategori))
                .filter(i -> durum == null || i.durum(bugun) == durum)
                .toList();
    }

    private static String kucult(String metin) {
        return metin == null ? "" : metin.strip().toLowerCase(TURKCE);
    }
}
