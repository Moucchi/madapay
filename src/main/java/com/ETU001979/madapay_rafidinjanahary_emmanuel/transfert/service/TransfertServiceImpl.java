package com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.service;

import com.ETU001979.madapay_rafidinjanahary_emmanuel.beneficiaire.service.BeneficiaireService;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.exception.SoldeInsuffisantException;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.model.Compte;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.service.CompteService;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.config.MadapayProperties;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.shared.validation.PreconditionVersion;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.dto.TransfertCreationRequest;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.exception.MontantTropFaibleException;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.exception.PlafondDepasseException;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.exception.TransfertIntrouvableException;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.exception.TransfertNonAnnulableException;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.model.Transfert;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.model.TransfertStatut;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.repository.TransfertRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
public class TransfertServiceImpl implements TransfertService {

    private final TransfertRepository repository;
    private final CompteService compteService;
    private final BeneficiaireService beneficiaireService;
    private final FraisCalculator fraisCalculator;
    private final MadapayProperties.RegleTransfert regles;
    private final Clock clock;

    public TransfertServiceImpl(TransfertRepository repository,
                                CompteService compteService,
                                BeneficiaireService beneficiaireService,
                                FraisCalculator fraisCalculator,
                                MadapayProperties properties,
                                Clock clock) {
        this.repository = repository;
        this.compteService = compteService;
        this.beneficiaireService = beneficiaireService;
        this.fraisCalculator = fraisCalculator;
        this.regles = properties.transfert();
        this.clock = clock;
    }

    @Override
    @Transactional
    public Transfert creer(TransfertCreationRequest requete) {
        UUID compteId = requete.getCompteSourceId();
        compteService.verrouiller(compteId);
        beneficiaireService.lire(compteId, requete.getBeneficiaireId());

        long montant = requete.getMontant();
        if (montant < regles.montantMin()) {
            throw new MontantTropFaibleException(montant, regles.montantMin());
        }
        Compte compte = compteService.lire(compteId);
        Instant maintenant = clock.instant().truncatedTo(ChronoUnit.MICROS);
        verifierPlafondJournalier(compte, montant, maintenant);

        long frais = fraisCalculator.calculer(montant);
        long totalDebite = montant + frais;
        if (!compte.peutDebiter(totalDebite)) {
            throw new SoldeInsuffisantException(compte.getSolde(), totalDebite);
        }

        compteService.debiter(compteId, totalDebite);
        return repository.save(Transfert.builder()
                .id(UUID.randomUUID())
                .compteSourceId(compteId)
                .beneficiaireId(requete.getBeneficiaireId())
                .montant(montant)
                .frais(frais)
                .totalDebite(totalDebite)
                .motif(requete.getMotif())
                .statut(TransfertStatut.EN_ATTENTE)
                .creeLe(maintenant)
                .build());
    }

    @Override
    public Transfert lire(UUID id) {
        Transfert transfert = trouver(id);
        return transfert.toBuilder()
                .statut(transfert.statutA(clock.instant(), regles.fenetreAnnulation()))
                .build();
    }

    @Override
    @Transactional
    public Transfert annuler(UUID id, String raison, String ifMatch) {
        UUID compteId = repository.findCompteSourceId(id).orElseThrow(() -> new TransfertIntrouvableException(id));
        compteService.verrouiller(compteId);
        Transfert transfert = trouver(id);
        Instant maintenant = clock.instant().truncatedTo(ChronoUnit.MICROS);
        TransfertStatut statut = transfert.statutA(maintenant, regles.fenetreAnnulation());
        PreconditionVersion.verifierIfMatch(ifMatch, transfert.version(statut));
        if (statut != TransfertStatut.EN_ATTENTE) {
            throw new TransfertNonAnnulableException(id, statut);
        }

        transfert.setStatut(TransfertStatut.ANNULEE);
        transfert.setMisAJourLe(maintenant);
        transfert.setRaisonAnnulation(raison);
        compteService.crediter(compteId, transfert.getTotalDebite());
        return transfert;
    }

    private Transfert trouver(UUID id) {
        return repository.findById(id).orElseThrow(() -> new TransfertIntrouvableException(id));
    }

    private void verifierPlafondJournalier(Compte compte, long montant, Instant maintenant) {
        LocalDate aujourdhui = LocalDate.ofInstant(maintenant, clock.getZone());
        long dejaTransfere = repository.findAllByCompteSourceId(compte.getId()).stream()
                .filter(Transfert::comptePourLePlafond)
                .filter(t -> LocalDate.ofInstant(t.getCreeLe(), clock.getZone()).equals(aujourdhui))
                .mapToLong(Transfert::getMontant)
                .sum();
        if (montant > compte.getPlafondJournalier() - dejaTransfere) {
            throw new PlafondDepasseException(dejaTransfere, montant, compte.getPlafondJournalier());
        }
    }
}
