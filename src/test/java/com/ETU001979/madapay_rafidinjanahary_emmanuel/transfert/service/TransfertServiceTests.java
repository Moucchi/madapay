package com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.service;

import com.ETU001979.madapay_rafidinjanahary_emmanuel.beneficiaire.service.BeneficiaireService;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.model.Compte;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.service.CompteService;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.service.PlafondJournalier;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.retrait.RetraitRepository;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.config.MadapayProperties;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.dto.TransfertCreationRequest;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.exception.PlafondDepasseException;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.exception.TransfertNonAnnulableException;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.model.Transfert;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.model.TransfertStatut;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.repository.TransfertRepository;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TransfertServiceTests {

    private static final Instant MAINTENANT = Instant.parse("2026-11-28T10:00:00Z");
    private static final long PLAFOND = 2_000_000;
    private static final Duration FENETRE = Duration.ofSeconds(60);

    private final UUID compteId = UUID.randomUUID();
    private final TransfertRepository repository = mock(TransfertRepository.class);
    private final CompteService comptes = mock(CompteService.class);
    private final FraisCalculator frais = mock(FraisCalculator.class);
    private final Clock clock = Clock.fixed(MAINTENANT, ZoneOffset.UTC);
    private final TransfertService service = new TransfertServiceImpl(
            repository, comptes, mock(BeneficiaireService.class), frais,
            new MadapayProperties(null, null, new MadapayProperties.RegleTransfert(100, FENETRE, null), null),
            clock, new PlafondJournalier(repository, mock(RetraitRepository.class), clock));

    @Test
    void accepteLePlafondExactHorsFraisEtRefuseToutDepassementSansDebit() {
        when(comptes.lire(compteId)).thenReturn(Compte.builder()
                        .id(compteId)
                        .solde(10_000_000)
                        .plafondJournalier(PLAFOND)
                        .build()
                );

        var existants = List.of(transfert(MAINTENANT, TransfertStatut.EN_ATTENTE),
                transfert(MAINTENANT, TransfertStatut.ANNULEE),
                transfert(MAINTENANT.minus(Duration.ofDays(1)), TransfertStatut.REUSSIE));
        when(repository.findAllByCompteSourceId(compteId)).thenReturn(existants);
        when(repository.save(any(Transfert.class))).thenAnswer(invocation -> {
            Transfert nouveau = invocation.getArgument(0);
            when(repository.findAllByCompteSourceId(compteId)).thenReturn(
                    List.of(existants.get(0), existants.get(1), existants.get(2), nouveau));
            return nouveau;
        });

        when(frais.calculer(500_000)).thenReturn(7_500L);

        Transfert accepte = service.creer(demande(500_000));

        assertThat(accepte.getTotalDebite()).isEqualTo(507_500);
        assertThatThrownBy(() -> service.creer(demande(100)))
                .isInstanceOf(PlafondDepasseException.class);
        verify(comptes).debiter(eq(compteId), anyLong());
        verify(comptes).debiter(compteId, 507_500);
        verify(repository).save(accepte);
    }

    @Test
    void annuleUnTransfertEnAttenteEtRembourseLeMontantAvecLesFrais() {
        Transfert transfert = transfert(MAINTENANT, TransfertStatut.EN_ATTENTE);
        when(repository.findCompteSourceId(transfert.getId())).thenReturn(Optional.of(compteId));
        when(repository.findById(transfert.getId())).thenReturn(Optional.of(transfert));

        Transfert annule = service.annuler(transfert.getId(), "Erreur de saisie", null);

        assertThat(annule.getStatut()).isEqualTo(TransfertStatut.ANNULEE);
        assertThat(annule.getRaisonAnnulation()).isEqualTo("Erreur de saisie");
        verify(comptes).crediter(compteId, 1_522_500);
    }

    @Test
    void refuseUneAnnulationQuandLaFenetreEstExpiree() {
        Transfert transfert = transfert(MAINTENANT.minus(FENETRE), TransfertStatut.EN_ATTENTE);
        when(repository.findCompteSourceId(transfert.getId())).thenReturn(Optional.of(compteId));
        when(repository.findById(transfert.getId())).thenReturn(Optional.of(transfert));

        assertThatThrownBy(() -> service.annuler(transfert.getId(), null, null))
                .isInstanceOf(TransfertNonAnnulableException.class);
        verify(comptes, never()).crediter(eq(compteId), anyLong());
        assertThat(transfert.getStatut()).isEqualTo(TransfertStatut.EN_ATTENTE);
    }

    private TransfertCreationRequest demande(long montant) {
        var demande = new TransfertCreationRequest();
        demande.setCompteSourceId(compteId);
        demande.setBeneficiaireId(UUID.randomUUID());
        demande.setMontant(montant);
        return demande;
    }

    private Transfert transfert(Instant creeLe, TransfertStatut statut) {
        return Transfert.builder()
                .id(UUID.randomUUID())
                .compteSourceId(compteId)
                .montant(1_500_000)
                .frais(22_500)
                .totalDebite(1_522_500)
                .statut(statut)
                .creeLe(creeLe)
                .build();
    }
}
