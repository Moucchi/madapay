package com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.service;

import com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.model.Compte;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.retrait.Retrait;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.retrait.RetraitRepository;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.exception.PlafondDepasseException;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.model.Transfert;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.repository.TransfertRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;

@Service
public class PlafondJournalier {

    private final TransfertRepository transferts;
    private final RetraitRepository retraits;
    private final Clock clock;

    public PlafondJournalier(TransfertRepository transferts, RetraitRepository retraits, Clock clock) {
        this.transferts = transferts;
        this.retraits = retraits;
        this.clock = clock;
    }

    // Les appelants détiennent le verrou du compte pendant le contrôle et le débit.
    public void verifier(Compte compte, long montant, Instant maintenant) {
        var zone = clock.getZone();
        var jour = LocalDate.ofInstant(maintenant, zone);
        long dejaTransfere = transferts.findAllByCompteSourceId(compte.getId()).stream()
                .filter(Transfert::comptePourLePlafond)
                .filter(t -> LocalDate.ofInstant(t.getCreeLe(), zone).equals(jour))
                .mapToLong(Transfert::getMontant)
                .sum();
        long dejaRetire = retraits.sommePourPlafond(compte.getId(), jour.atStartOfDay(zone).toInstant(),
                jour.plusDays(1).atStartOfDay(zone).toInstant(), maintenant,
                Retrait.Statut.VALIDE, Retrait.Statut.EN_ATTENTE);
        long dejaConsomme = dejaTransfere + dejaRetire;
        if (montant > compte.getPlafondJournalier() - dejaConsomme) {
            throw new PlafondDepasseException(dejaConsomme, montant, compte.getPlafondJournalier());
        }
    }
}
