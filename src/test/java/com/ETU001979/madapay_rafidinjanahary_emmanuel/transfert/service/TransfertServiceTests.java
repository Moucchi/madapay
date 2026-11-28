package com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.service;

import com.ETU001979.madapay_rafidinjanahary_emmanuel.beneficiaire.service.BeneficiaireService;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.model.Compte;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.service.CompteService;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.config.MadapayProperties;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.dto.TransfertCreationRequest;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.exception.PlafondDepasseException;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.exception.TransfertNonAnnulableException;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.model.Transfert;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.model.TransfertStatut;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.repository.InMemoryTransfertRepository;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
    private final InMemoryTransfertRepository repository = new InMemoryTransfertRepository();
    private final CompteService comptes = mock(CompteService.class);
    private final FraisCalculator frais = mock(FraisCalculator.class);
    private final TransfertService service = new TransfertServiceImpl(
            repository, comptes, mock(BeneficiaireService.class), frais,
            new MadapayProperties(null, null, new MadapayProperties.RegleTransfert(100, FENETRE, null)),
            Clock.fixed(MAINTENANT, ZoneOffset.UTC));

    @Test
    void accepteLePlafondExactHorsFraisEtRefuseToutDepassementSansDebit() {
        when(comptes.lire(compteId)).thenReturn(Compte.builder()
                        .id(compteId)
                        .solde(10_000_000)
                        .plafondJournalier(PLAFOND)
                        .build()
                );

        repository.save(transfert(MAINTENANT, TransfertStatut.EN_ATTENTE));
        repository.save(transfert(MAINTENANT, TransfertStatut.ANNULEE));
        repository.save(transfert(MAINTENANT.minus(Duration.ofDays(1)), TransfertStatut.REUSSIE));

        when(frais.calculer(500_000)).thenReturn(7_500L);

        Transfert accepte = service.creer(demande(500_000));

        assertThat(accepte.getTotalDebite()).isEqualTo(507_500);
        assertThatThrownBy(() -> service.creer(demande(100)))
                .isInstanceOf(PlafondDepasseException.class);
        verify(comptes).debiter(eq(compteId), anyLong());
        verify(comptes).debiter(compteId, 507_500);
        assertThat(repository.findAllByCompteSource(compteId)).hasSize(4);
    }

    @Test
    void annuleUnTransfertEnAttenteEtRembourseLeMontantAvecLesFrais() {
        Transfert transfert = repository.save(transfert(MAINTENANT, TransfertStatut.EN_ATTENTE));

        Transfert annule = service.annuler(transfert.getId(), "Erreur de saisie", null);

        assertThat(annule.getStatut()).isEqualTo(TransfertStatut.ANNULEE);
        assertThat(annule.getRaisonAnnulation()).isEqualTo("Erreur de saisie");
        assertThat(repository.findById(transfert.getId())).contains(annule);
        verify(comptes).crediter(compteId, 1_522_500);
    }

    @Test
    void refuseUneAnnulationQuandLaFenetreEstExpiree() {
        Transfert transfert = repository.save(transfert(MAINTENANT.minus(FENETRE), TransfertStatut.EN_ATTENTE));

        assertThatThrownBy(() -> service.annuler(transfert.getId(), null, null))
                .isInstanceOf(TransfertNonAnnulableException.class);
        verify(comptes, never()).crediter(eq(compteId), anyLong());
        assertThat(repository.findById(transfert.getId())).contains(transfert);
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
