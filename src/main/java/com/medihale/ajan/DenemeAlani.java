package com.medihale.ajan;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.util.Collection;
import java.util.Set;

/**
 * Ajanın denediği bir bölüm (ihale formu, kapalı teklif). Senaryoyu model üretir; çalıştırmak, doğru olup olmadığına
 * karar vermek ve hangi kuralın denendiğini söylemek koda aittir.
 */
interface DenemeAlani<S, D> {

    String gorev();

    /** Tek bir senaryonun JSON şeması. "gereksinim" alanını döngü ekler. */
    String senaryoSemasi();

    Gereksinimler gereksinimler();

    /** Modele, henüz denenmemiş kurallar için ne istendiğini anlatır. */
    String istek(Set<String> eksik);

    /** Senaryo kullanılamayacak kadar eksikse null döner. */
    S ayikla(JsonNode n);

    /** Aynı senaryonun iki kez çalıştırılmasını önler. */
    String anahtar(S senaryo);

    D dene(S senaryo) throws IOException, InterruptedException;

    Set<String> denenen(D deneme);

    /** Eksik kuralları hedefleyip tutturamayan denemeleri modele açıklar. */
    String geriBildirim(Collection<D> denemeler, Set<String> eksik);
}
