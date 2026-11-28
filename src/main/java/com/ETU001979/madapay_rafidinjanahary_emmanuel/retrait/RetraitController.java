package com.ETU001979.madapay_rafidinjanahary_emmanuel.retrait;

import com.ETU001979.madapay_rafidinjanahary_emmanuel.auth.service.DroitsCompte;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.shared.validation.CorpsStrict;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.shared.validation.IdempotencyKey;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/retraits")
public class RetraitController {

    private final RetraitService service;
    private final DroitsCompte droits;

    public RetraitController(RetraitService service, DroitsCompte droits) {
        this.service = service;
        this.droits = droits;
    }

    @PostMapping
    public ResponseEntity<RetraitCree> creer(@AuthenticationPrincipal Jwt jeton,
                                             @RequestHeader(value = IdempotencyKey.EN_TETE, required = false)
                                             String cleIdempotence,
                                             @Valid @RequestBody Creation corps) {
        droits.exigerLecture(jeton, corps.getCompteSourceId());
        String cle = IdempotencyKey.exiger(cleIdempotence);
        corps.exigerAucunChampInconnu();
        var creation = service.creer(corps.getCompteSourceId(), corps.getMontant(), cle);
        Retrait retrait = creation.retrait();
        var adresse = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}").buildAndExpand(retrait.getId()).toUri();
        var reponse = creation.rejouee()
                ? ResponseEntity.ok().location(adresse).header("Idempotency-Replayed", "true")
                : ResponseEntity.created(adresse);
        return reponse.cacheControl(CacheControl.noStore())
                .body(new RetraitCree(retrait.getId(), retrait.getCode(), retrait.getCompteSourceId(),
                        retrait.getMontant(), retrait.getFrais(), retrait.totalDebite(), Retrait.Statut.EN_ATTENTE,
                        retrait.getCreeLe(), retrait.getExpireLe()));
    }

    @GetMapping("/{retraitId}")
    public ResponseEntity<RetraitConsulte> lire(@AuthenticationPrincipal Jwt jeton, @PathVariable UUID retraitId) {
        Retrait retrait = service.lire(retraitId);
        droits.exigerTitulaireOuAdmin(jeton, retrait.getCompteSourceId());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new RetraitConsulte(retrait.getId(), retrait.getCompteSourceId(), retrait.getMontant(),
                        retrait.getFrais(), retrait.totalDebite(), retrait.getStatut(), retrait.getCreeLe(),
                        retrait.getExpireLe(), retrait.getValideLe()));
    }

    @PostMapping("/validations")
    public ResponseEntity<RetraitValide> valider(@Valid @RequestBody Validation corps) {
        corps.exigerAucunChampInconnu();
        Retrait retrait = service.valider(corps.getCode());
        return ResponseEntity.ok()
                .body(new RetraitValide(retrait.getId(), retrait.getMontant(),
                        retrait.getStatut(), retrait.getValideLe()));
    }

    @Getter
    @Setter
    public static class Creation extends CorpsStrict {
        @JsonProperty("compte_source_id")
        @NotNull
        private UUID compteSourceId;
        @NotNull
        @Positive
        private Long montant;
    }

    @Getter
    @Setter
    public static class Validation extends CorpsStrict {
        @NotNull
        private UUID code;
    }

    public record RetraitCree(UUID id, UUID code,
                             @JsonProperty("compte_source_id") UUID compteSourceId,
                             long montant, long frais, @JsonProperty("total_debite") long totalDebite,
                             Retrait.Statut statut, @JsonProperty("cree_le") Instant creeLe,
                             @JsonProperty("expire_le") Instant expireLe) {}

    public record RetraitConsulte(UUID id, @JsonProperty("compte_source_id") UUID compteSourceId,
                                  long montant, long frais, @JsonProperty("total_debite") long totalDebite,
                                  Retrait.Statut statut, @JsonProperty("cree_le") Instant creeLe,
                                  @JsonProperty("expire_le") Instant expireLe,
                                  @JsonInclude(JsonInclude.Include.NON_NULL)
                                  @JsonProperty("valide_le") Instant valideLe) {}

    public record RetraitValide(@JsonProperty("retrait_id") UUID retraitId, long montant,
                               Retrait.Statut statut, @JsonProperty("valide_le") Instant valideLe) {}
}
