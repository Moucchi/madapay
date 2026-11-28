package com.ETU001979.madapay_rafidinjanahary_emmanuel;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;

import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;

@TestPropertySource(properties = "madapay.retrait.validite-code=1m")
class RetraitConformiteTests extends ConformiteHttp {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void debitAvecFraisEtUneSeuleValidationConcurrente() throws Exception {
        String compte = compteId("rasoa");
        long avant = solde(compte);
        String client = jeton("rasoa");
        String cle = UUID.randomUUID().toString();
        var creation = creer(compte, 2000, client, cle);
        var retrait = corps(creation, 201);
        assertThat(retrait.required("frais").longValue()).isEqualTo(50);
        assertThat(solde(compte)).isEqualTo(avant - 2050);
        assertThat(Duration.between(Instant.parse(retrait.required("cree_le").stringValue()),
                Instant.parse(retrait.required("expire_le").stringValue()))).isEqualTo(Duration.ofMinutes(1));

        String code = retrait.required("code").stringValue();
        var agent = validerEnParallele(code, jeton("agent"));
        var admin = validerEnParallele(code, jeton("admin"));
        var reponses = java.util.List.of(agent.join(), admin.join());
        assertThat(reponses).extracting(HttpResponse::statusCode).containsExactlyInAnyOrder(200, 409);
        for (var reponse : reponses) {
            if (reponse.statusCode() == 200) {
                var confirmation = corps(reponse, 200);
                assertThat(confirmation.required("montant").longValue()).isEqualTo(2000);
                assertThat(confirmation.required("statut").stringValue()).isEqualTo("VALIDE");
                assertThat(confirmation.required("retrait_id").stringValue())
                        .isEqualTo(retrait.required("id").stringValue());
            } else {
                verifierProbleme(reponse, 409, "CODE_RETRAIT_DEJA_UTILISE");
            }
        }
        var consultation = corps(lire(cheminDuRetrait(creation), client), 200);
        assertThat(consultation.required("statut").stringValue()).isEqualTo("VALIDE");
        assertThat(consultation.hasNonNull("valide_le")).isTrue();
        assertThat(corps(creer(compte, 2000, client, cle), 200)).isEqualTo(retrait);
        assertThat(solde(compte)).isEqualTo(avant - 2050);
    }

    @Test
    void expirationRembourseAutomatiquementLeMontantEtLesFraisUneSeuleFois() throws Exception {
        String compte = compteId("andry");
        long avant = solde(compte);
        String client = jeton("andry");
        var creation = creer(compte, 2000, client);
        var retrait = corps(creation, 201);
        assertThat(solde(compte)).isEqualTo(avant - 2050);
        jdbc.update("update retraits set expire_le = current_timestamp where id = ?",
                UUID.fromString(retrait.required("id").stringValue()));

        long limite = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (solde(compte) != avant && System.nanoTime() < limite) {
            Thread.sleep(100);
        }
        assertThat(solde(compte)).isEqualTo(avant);

        String code = retrait.required("code").stringValue();
        String agent = jeton("agent");
        verifierProbleme(valider(code, agent), 409, "CODE_RETRAIT_EXPIRE");
        verifierProbleme(valider(code, agent), 409, "CODE_RETRAIT_EXPIRE");
        assertThat(corps(lire(cheminDuRetrait(creation), client), 200).required("statut").stringValue())
                .isEqualTo("EXPIRE");
        assertThat(solde(compte)).isEqualTo(avant);
    }

    @Test
    void refuseLesRolesEtComptesNonAutorisesEtLesCodesInconnus() throws Exception {
        String compte = compteId("miora");
        String client = jeton("miora");
        String agent = jeton("agent");
        String codeInconnu = UUID.randomUUID().toString();
        verifierProbleme(creer(compte, 2000, jeton("andry")), 403, "INTERDIT");
        verifierProbleme(creer(compte, 2000, agent), 403, "INTERDIT");
        verifierProbleme(valider(codeInconnu, client), 403, "INTERDIT");
        verifierProbleme(valider(codeInconnu, agent), 404, "INTROUVABLE");
    }

    @Test
    void autoriseLAdministrateurACreerConsulterEtValiderUnRetraitPourUnClient() throws Exception {
        String compte = compteId("miora");
        String admin = jeton("admin");
        long avant = solde(compte);

        var creation = creer(compte, 100, admin);
        var retrait = corps(creation, 201);
        assertThat(retrait.required("compte_source_id").stringValue()).isEqualTo(compte);
        assertThat(solde(compte)).isEqualTo(avant - 100);
        String chemin = cheminDuRetrait(creation);
        assertThat(corps(lire(chemin, admin), 200).required("statut").stringValue()).isEqualTo("EN_ATTENTE");
        corps(valider(retrait.required("code").stringValue(), admin), 200);
        assertThat(corps(lire(chemin, admin), 200).required("statut").stringValue()).isEqualTo("VALIDE");
        assertThat(solde(compte)).isEqualTo(avant - 100);
    }

    @Test
    void refuseLeSoldeInsuffisantEtLePlafondDepasseSansDebiter() throws Exception {
        String compte = compteId("miora");
        long avant = solde(compte);
        verifierProbleme(creer(compte, avant + 1, jeton("miora")), 422, "SOLDE_INSUFFISANT");
        assertThat(solde(compte)).isEqualTo(avant);

        String comptePlafond = compteId("plafond");
        long avantPlafond = solde(comptePlafond);
        String client = jeton("plafond");
        var retrait = corps(creer(comptePlafond, 1_999_900, client), 201);
        try {
            verifierProbleme(creer(comptePlafond, 101, client), 422, "PLAFOND_DEPASSE");
            assertThat(solde(comptePlafond)).isEqualTo(avantPlafond - retrait.required("total_debite").longValue());
        } finally {
            var id = UUID.fromString(retrait.required("id").stringValue());
            jdbc.update("update retraits set expire_le = current_timestamp where id = ?", id);
        }
    }

    @Test
    void rejoueUneCreationConcurrenteSansNouveauDebitEtRefuseUnMontantDifferent() throws Exception {
        String compte = compteId("rasoa");
        String client = jeton("rasoa");
        String cle = UUID.randomUUID().toString();
        long avant = solde(compte);
        verifierProbleme(creer(compte, 2000, client, null), 400, "VALIDATION");
        verifierProbleme(creer(compte, 2000, client, "trop"), 400, "VALIDATION");
        assertThat(solde(compte)).isEqualTo(avant);

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var premiere = executor.submit(() -> creer(compte, 2000, client, cle));
            var seconde = executor.submit(() -> creer(compte, 2000, client, cle));
            var reponses = java.util.List.of(premiere.get(), seconde.get());
            assertThat(reponses).extracting(HttpResponse::statusCode).containsExactlyInAnyOrder(201, 200);

            var creation = reponses.stream().filter(r -> r.statusCode() == 201).findFirst().orElseThrow();
            var rejeu = reponses.stream().filter(r -> r.statusCode() == 200).findFirst().orElseThrow();
            assertThat(rejeu.headers().firstValue("Idempotency-Replayed")).contains("true");
            assertThat(rejeu.headers().firstValue("Cache-Control")).contains("no-store");
            assertThat(rejeu.headers().firstValue("Location")).isEqualTo(creation.headers().firstValue("Location"));
            assertThat(corps(rejeu, 200)).isEqualTo(corps(creation, 201));
        }

        verifierProbleme(creer(compte, 3000, client, cle), 409, "IDEMPOTENCE_CONFLIT");
        assertThat(solde(compte)).isEqualTo(avant - 2050);
    }

    @Test
    void exposeLeRetraitAuTitulaireEtALAdminSansLeCodeEtIsoleLesClesParCompte() throws Exception {
        String compte = compteId("rasoa");
        String autreCompte = compteId("andry");
        String client = jeton("rasoa");
        String autreClient = jeton("andry");
        String cle = UUID.randomUUID().toString();
        var creation = creer(compte, 100, client, cle);
        var retrait = corps(creation, 201);
        var autreRetrait = corps(creer(autreCompte, 100, autreClient, cle), 201);
        assertThat(autreRetrait.required("id")).isNotEqualTo(retrait.required("id"));
        String chemin = cheminDuRetrait(creation);
        assertThat(chemin).isEqualTo("/retraits/" + retrait.required("id").stringValue());

        var consultation = corps(lire(chemin, client), 200);
        assertThat(consultation.required("id")).isEqualTo(retrait.required("id"));
        assertThat(consultation.required("statut").stringValue()).isEqualTo("EN_ATTENTE");
        assertThat(consultation.has("code")).isFalse();
        assertThat(corps(lire(chemin, jeton("admin")), 200)).isEqualTo(consultation);
        verifierProbleme(lire(chemin, autreClient), 403, "INTERDIT");
        verifierProbleme(lire(chemin, jeton("agent")), 403, "INTERDIT");
        verifierProbleme(envoyerSansAuthentification(requete(chemin).GET()), 401, "NON_AUTHENTIFIE");
        verifierProbleme(lire("/retraits/" + UUID.randomUUID(), client), 404, "INTROUVABLE");
    }

    private long solde(String compte) throws Exception {
        return corps(get("/comptes/" + compte), 200).required("solde").longValue();
    }

    private HttpResponse<String> creer(String compte, long montant, String jeton) throws Exception {
        return creer(compte, montant, jeton, UUID.randomUUID().toString());
    }

    private HttpResponse<String> creer(String compte, long montant, String jeton, String cle) throws Exception {
        var requete = requete("/retraits");
        if (cle != null) {
            requete.header("Idempotency-Key", cle);
        }
        return post(requete, jeton, JSON.createObjectNode()
                .put("compte_source_id", compte).put("montant", montant).toString());
    }

    private static String cheminDuRetrait(HttpResponse<String> creation) {
        return URI.create(creation.headers().firstValue("Location").orElseThrow()).getPath();
    }

    private HttpResponse<String> lire(String chemin, String jeton) throws Exception {
        return envoyer(requete(chemin).header("Authorization", "Bearer " + jeton).GET());
    }

    private HttpResponse<String> valider(String code, String jeton) throws Exception {
        return post(requete("/retraits/validations"), jeton, JSON.createObjectNode().put("code", code).toString());
    }

    private CompletableFuture<HttpResponse<String>> validerEnParallele(String code, String jeton) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return valider(code, jeton);
            } catch (Exception erreur) {
                throw new java.util.concurrent.CompletionException(erreur);
            }
        });
    }

    private HttpResponse<String> post(HttpRequest.Builder requete, String jeton, String corps) throws Exception {
        return envoyer(requete.header("Authorization", "Bearer " + jeton)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(corps)));
    }
}
