
package de.campusshop.dispatch.service;

import de.campusshop.dispatch.model.Tariff;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class ChargeCalculatorPairwiseTest {

    private final ChargeCalculator calculator =
            new ChargeCalculator();

    @ParameterizedTest(
            name = "Base={0}, Price={1}, Surcharge={2}"
    )
    @CsvSource({
            "0.00,   0.00,  0.00,  0.00",
            "0.00,   1.20,  0.10,  3.30",
            "0.00,   50.00, 1.00, 250.00",
            "4.50,   0.00,  0.10,  4.95",
            "4.50,   1.20,  1.00, 15.00",
            "4.50,   50.00, 0.00, 129.50",
            "100.00, 0.00,  1.00, 200.00",
            "100.00, 1.20,  0.00, 103.00",
            "100.00, 50.00, 0.10, 247.50"
    })
    void verifiesPairwiseTariffCombinations(
            String base,
            String price,
            String surcharge,
            String expected
    ) {

        Tariff tariff = new Tariff(
                "PAIRWISE",
                "Pairwise Test Tariff",
                new BigDecimal(base),
                new BigDecimal(price),
                new BigDecimal(surcharge)
        );

        BigDecimal result = calculator.charge(
                tariff,
                new BigDecimal("2.5")
        );

        assertThat(result)
                .isEqualTo(new BigDecimal(expected));
    }
}
