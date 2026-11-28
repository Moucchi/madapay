package com.ETU001979.madapay_rafidinjanahary_emmanuel.retrait;

import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;

@Component
@EnableScheduling
class ExpirationRetraits {

    private final RetraitRepository retraits;
    private final RetraitService service;
    private final Clock clock;

    ExpirationRetraits(RetraitRepository retraits, RetraitService service, Clock clock) {
        this.retraits = retraits;
        this.service = service;
        this.clock = clock;
    }

    @Scheduled(fixedDelay = 1000)
    void rembourserRetraitsExpires() {
        retraits.findCodesAEcheance(Retrait.Statut.EN_ATTENTE, clock.instant()).forEach(service::expirer);
    }
}
