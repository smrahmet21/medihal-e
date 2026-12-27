package com.medihale.ajan;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** Testlerin ve ajanın günü ilerletebildiği saat. */
public class IlerleyenSaat extends Clock {

    private volatile Instant an = Instant.now();

    public void ilerlet(int gun) {
        an = an.plus(Duration.ofDays(gun));
    }

    public LocalDate bugun() {
        return LocalDate.now(this);
    }

    @Override
    public Instant instant() {
        return an;
    }

    @Override
    public ZoneId getZone() {
        return ZoneId.of("Europe/Istanbul");
    }

    @Override
    public Clock withZone(ZoneId bolge) {
        return Clock.fixed(an, bolge);
    }
}
