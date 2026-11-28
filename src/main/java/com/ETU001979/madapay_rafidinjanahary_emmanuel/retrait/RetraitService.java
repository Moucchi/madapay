package com.ETU001979.madapay_rafidinjanahary_emmanuel.retrait;

import com.ETU001979.madapay_rafidinjanahary_emmanuel.auth.service.DroitsCompte;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.service.CompteService;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.service.PlafondJournalier;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.config.MadapayProperties;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.shared.error.Code;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.shared.error.ConflitException;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.shared.error.RessourceIntrouvableException;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.exception.IdempotenceConflitException;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.exception.MontantTropFaibleException;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.service.FraisCalculator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
public class RetraitService {

    private final RetraitRepository retraits;
    private final CompteService comptes;
    private final DroitsCompte droits;
    private final PlafondJournalier plafond;
    private final FraisCalculator frais;
    private final Clock clock;
    private final long montantMin;
    private final Duration validiteCode;

    public RetraitService(RetraitRepository retraits, CompteService comptes, PlafondJournalier plafond,
                          FraisCalculator frais, Clock clock, MadapayProperties properties, DroitsCompte droits) {
        this.retraits = retraits;
        this.comptes = comptes;
        this.droits = droits;
        this.plafond = plafond;
        this.frais = frais;
        this.clock = clock;
        this.montantMin = properties.transfert().montantMin();
        this.validiteCode = properties.retrait().validiteCode();
    }

    @Transactional
    public Creation creer(UUID compteId, long montant, String cleIdempotence) {
        droits.exigerTitulaireOuAdmin(compteId);
        comptes.verrouiller(compteId);
        var existant = retraits.findByCompteSourceIdAndCleIdempotence(compteId, cleIdempotence);
        if (existant.isPresent()) {
            Retrait retrait = existant.get();
            if (retrait.getMontant() != montant) {
                throw new IdempotenceConflitException();
            }
            return new Creation(retrait, true);
        }

        if (montant < montantMin) {
            throw new MontantTropFaibleException(montant, montantMin);
        }
        Instant maintenant = maintenant();
        plafond.verifier(comptes.lire(compteId), montant, maintenant);
        Retrait retrait = Retrait.builder()
                .id(UUID.randomUUID())
                .code(UUID.randomUUID())
                .compteSourceId(compteId)
                .cleIdempotence(cleIdempotence)
                .montant(montant)
                .frais(frais.calculer(montant))
                .creeLe(maintenant)
                .expireLe(maintenant.plus(validiteCode))
                .statut(Retrait.Statut.EN_ATTENTE)
                .build();
        comptes.debiter(compteId, retrait.totalDebite());
        return new Creation(retraits.save(retrait), false);
    }

    @Transactional(readOnly = true)
    public Retrait lire(UUID id) {
        Retrait retrait = retraits.findById(id).orElseThrow(RetraitIntrouvable::new);
        if (retrait.doitExpirer(maintenant())) {
            return retrait.toBuilder().statut(Retrait.Statut.EXPIRE).build();
        }
        return retrait;
    }

    @Transactional(noRollbackFor = CodeExpire.class)
    public Retrait valider(UUID code) {
        droits.exigerAgentOuAdmin();
        UUID compteId = retraits.findCompteSourceIdByCode(code).orElseThrow(CodeInconnu::new);
        comptes.verrouiller(compteId);
        Retrait retrait = retraits.findByCode(code).orElseThrow(CodeInconnu::new);
        Instant maintenant = maintenant();
        rembourserSiExpire(retrait, maintenant);
        switch (retrait.getStatut()) {
            case EXPIRE -> throw new CodeExpire();
            case VALIDE -> throw new CodeDejaUtilise();
            case EN_ATTENTE -> {
                retrait.setStatut(Retrait.Statut.VALIDE);
                retrait.setValideLe(maintenant);
            }
        }
        return retrait;
    }

    @Transactional
    public void expirer(UUID code) {
        UUID compteId = retraits.findCompteSourceIdByCode(code).orElseThrow(CodeInconnu::new);
        comptes.verrouiller(compteId);
        Retrait retrait = retraits.findByCode(code).orElseThrow(CodeInconnu::new);
        rembourserSiExpire(retrait, maintenant());
    }

    private void rembourserSiExpire(Retrait retrait, Instant maintenant) {
        if (retrait.doitExpirer(maintenant)) {
            comptes.crediter(retrait.getCompteSourceId(), retrait.totalDebite());
            retrait.setStatut(Retrait.Statut.EXPIRE);
        }
    }

    private Instant maintenant() {
        return clock.instant().truncatedTo(ChronoUnit.MICROS);
    }

    public record Creation(Retrait retrait, boolean rejouee) {}

    static final class RetraitIntrouvable extends RessourceIntrouvableException {
        RetraitIntrouvable() {
            super("Ce retrait est introuvable.");
        }
    }

    static final class CodeInconnu extends RessourceIntrouvableException {
        CodeInconnu() {
            super("Ce code de retrait est inconnu.");
        }
    }

    static final class CodeExpire extends ConflitException {
        CodeExpire() {
            super(Code.CODE_RETRAIT_EXPIRE, "Ce code de retrait a expiré.");
        }
    }

    static final class CodeDejaUtilise extends ConflitException {
        CodeDejaUtilise() {
            super(Code.CODE_RETRAIT_DEJA_UTILISE, "Ce code de retrait a déjà été utilisé.");
        }
    }
}
