package com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.service;

import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.dto.TransfertCreationRequest;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.exception.IdempotenceConflitException;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.model.Transfert;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.model.CreationTransfert;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.model.TransfertStatut;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.repository.CreationTransfertRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
public class CreationTransfertIdempotente {

    private final TransfertService transferts;
    private final CreationTransfertRepository repository;

    public CreationTransfertIdempotente(TransfertService transferts, CreationTransfertRepository repository) {
        this.transferts = transferts;
        this.repository = repository;
    }

    @Transactional
    public Resultat creer(String cle, TransfertCreationRequest requete) {
        repository.verrouillerCle(cle);
        var creation = repository.findById(cle);
        if (creation.isEmpty()) {
            var nouveau = transferts.creer(requete);
            repository.save(new CreationTransfert(cle, nouveau));
            return new Resultat(nouveau, false);
        }

        var transfert = creation.get().getTransfert();
        if (!transfert.getCompteSourceId().equals(requete.getCompteSourceId())
                || !transfert.getBeneficiaireId().equals(requete.getBeneficiaireId())
                || transfert.getMontant() != requete.getMontant()
                || !Objects.equals(transfert.getMotif(), requete.getMotif())) {
            throw new IdempotenceConflitException();
        }
        var initial = transfert.toBuilder()
                .statut(TransfertStatut.EN_ATTENTE).misAJourLe(null).raisonAnnulation(null).build();
        return new Resultat(initial, true);
    }

    public record Resultat(Transfert transfert, boolean rejoue) {
    }

}
