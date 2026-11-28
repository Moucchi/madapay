package com.ETU001979.madapay_rafidinjanahary_emmanuel;

import com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.service.CompteService;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.shared.error.Code;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class ErreurInattendueConformiteTests extends ConformiteHttp {

    @MockitoBean
    CompteService compteService;

    @Test
    void exceptionNonPrevueRenvoieUnProbleme500() throws Exception {
        when(compteService.lister(any()))
                .thenThrow(new NullPointerException("détail interne secret : base indisponible"));

        var reponse = get("/comptes");
        var probleme = verifierProbleme(reponse, 500, Code.ERREUR_INATTENDUE.name());

        assertThat(probleme.required("type").stringValue()).endsWith(Code.ERREUR_INATTENDUE.slug());
        assertThat(probleme.required("title").stringValue()).isEqualTo(Code.ERREUR_INATTENDUE.titre());
        assertThat(probleme.required("instance").stringValue()).isEqualTo("/comptes");
        assertThat(reponse.body()).doesNotContain("secret", "IllegalStateException", "at com.");
    }
}