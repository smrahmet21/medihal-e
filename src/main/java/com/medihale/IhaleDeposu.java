package com.medihale;

import java.util.List;
import java.util.Optional;

public interface IhaleDeposu {

    long ekle(Ihale ihale);

    List<Ihale> hepsi();

    Optional<Ihale> bul(long id);
}
