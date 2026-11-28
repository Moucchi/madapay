package com.ETU001979.madapay_rafidinjanahary_emmanuel.retrait;

import com.ETU001979.madapay_rafidinjanahary_emmanuel.auth.service.DroitsCompte;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.model.Role;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.service.CompteService;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.compte.service.PlafondJournalier;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.config.MadapayProperties;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.shared.error.NonAuthentifieException;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.service.FraisCalculator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class RetraitServiceDroitsTests {

    private final RetraitRepository retraits = mock(RetraitRepository.class);
    private final CompteService comptes = mock(CompteService.class);
    private final RetraitService service = new RetraitService(retraits, comptes, mock(PlafondJournalier.class),
            mock(FraisCalculator.class), Clock.systemUTC(),
            new MadapayProperties(null, null, new MadapayProperties.RegleTransfert(100, Duration.ofMinutes(1), null),
                    new MadapayProperties.RegleRetrait(Duration.ofSeconds(10))),
            new DroitsCompte());

    @AfterEach
    void viderContexte() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void refuseLaCreationParUnAgent() {
        UUID compte = UUID.randomUUID();
        authentifier(Role.AGENT, compte);

        assertThatThrownBy(() -> service.creer(compte, 2000, "cle-creation"))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(retraits, comptes);
    }

    @Test
    void refuseLaCreationDepuisLeCompteDUnAutreClient() {
        authentifier(Role.CLIENT, UUID.randomUUID());

        assertThatThrownBy(() -> service.creer(UUID.randomUUID(), 2000, "cle-creation"))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(retraits, comptes);
    }

    @Test
    void refuseLaValidationParUnClientAvantDeChercherLeCode() {
        authentifier(Role.CLIENT, UUID.randomUUID());

        assertThatThrownBy(() -> service.valider(UUID.randomUUID()))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(retraits, comptes);
    }

    @Test
    void refuseLesDeuxOperationsSansAuthentification() {
        assertThatThrownBy(() -> service.creer(UUID.randomUUID(), 2000, "cle-creation"))
                .isInstanceOf(NonAuthentifieException.class);
        assertThatThrownBy(() -> service.valider(UUID.randomUUID()))
                .isInstanceOf(NonAuthentifieException.class);
        verifyNoInteractions(retraits, comptes);
    }

    private static void authentifier(Role role, UUID compte) {
        Jwt jwt = Jwt.withTokenValue("jeton-de-test")
                .header("alg", "HS256")
                .subject(compte.toString())
                .claim("role", role.name())
                .build();
        var contexte = SecurityContextHolder.createEmptyContext();
        contexte.setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
        SecurityContextHolder.setContext(contexte);
    }
}
