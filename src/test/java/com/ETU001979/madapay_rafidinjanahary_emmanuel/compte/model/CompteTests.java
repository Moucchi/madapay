package com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.model;

import com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.exception.SoldeInsuffisantException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CompteTests {

    private final Compte compte = Compte.builder().solde(1_000).build();

    @Test
    void debiterDiminueLeSolde() {
        compte.debiter(400);

        assertThat(compte.getSolde()).isEqualTo(600);
    }

    @Test
    void soldeInsuffisantRefuseLeDebitSansModifierLeCompte() {
        assertThatThrownBy(() -> compte.debiter(1_001))
                .isInstanceOf(SoldeInsuffisantException.class);
        assertThat(compte.getSolde()).isEqualTo(1_000);
    }

    @Test
    void crediterAugmenteLeSolde() {
        compte.crediter(400);

        assertThat(compte.getSolde()).isEqualTo(1_400);
    }
}
