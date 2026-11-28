package com.ETU001979.madapay_rafidinjanahary_emmanuel.transfert.service;

import com.ETU001979.madapay_rafidinjanahary_emmanuel.config.MadapayProperties;
import com.ETU001979.madapay_rafidinjanahary_emmanuel.config.MadapayProperties.RegleTransfert;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class FraisCalculatorTests {

    private final FraisCalculator calculateur = new FraisCalculator(new MadapayProperties(null, null,
            new RegleTransfert(100, Duration.ofSeconds(60),
                    new RegleTransfert.Frais(1_000, 50, new BigDecimal("1.5"))), null));

    @ParameterizedTest
    @CsvSource({"1000, 0", "1001, 50", "2000, 50", "33333, 500"})
    void calculeLesFrais(long montant, long fraisAttendus) {
        assertThat(calculateur.calculer(montant)).isEqualTo(fraisAttendus);
    }
}
