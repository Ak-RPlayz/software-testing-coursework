
package de.campusshop.dispatch.service;

import de.campusshop.dispatch.model.Tariff;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class ChargeCalculatorExtendedTest {

    private final ChargeCalculator calculator =
            new ChargeCalculator();

    private Tariff tariff(
            String baseFee,
            String pricePerKg,
            String surcharge
    ) {
        return new Tariff(
                "TEST",
                "Test Service",
                new BigDecimal(baseFee),
                new BigDecimal(pricePerKg),
                new BigDecimal(surcharge)
        );
    }

    // CC05-CC07: Boundary value analysis
    @ParameterizedTest(name = "Round {0} to {1}")
    @CsvSource({
            "1.0049, 1.00",
            "1.0050, 1.01",
            "1.0051, 1.01"
    })
    void testsRoundingBoundaries(
            String value,
            String expected
    ) {
        Tariff tariff = tariff(value, "0", "0");

        BigDecimal result = calculator.charge(
                tariff, BigDecimal.ONE
        );

        assertThat(result)
                .isEqualTo(new BigDecimal(expected));
    }

    // CC08: Very small positive weight
    @Test
    void calculatesChargeForSmallWeight() {
        Tariff tariff = tariff("4.50", "1.20", "0");

        BigDecimal result = calculator.charge(
                tariff, new BigDecimal("0.0001")
        );

        assertThat(result)
                .isEqualTo(new BigDecimal("4.50"));
    }

    // CC09: Large weight
    @Test
    void calculatesChargeForLargeWeight() {
        Tariff tariff = tariff("4.50", "1.20", "0.10");

        BigDecimal result = calculator.charge(
                tariff, new BigDecimal("1000")
        );

        assertThat(result)
                .isEqualTo(new BigDecimal("1324.95"));
    }

    // CC10-CC14: Numerical equivalence partitions
    @ParameterizedTest(name =
            "Base={0}, Price={1}, Surcharge={2}, Weight={3}")
    @CsvSource({
            "0.00, 2.00, 0.10, 3.00, 6.60",
            "4.50, 0.00, 0.10, 3.00, 4.95",
            "4.50, 1.20, 0.00, 2.50, 7.50",
            "4.50, 1.20, 1.00, 2.50, 15.00",
            "0.00, 0.00, 0.00, 1.00, 0.00"
    })
    void testsTariffPartitions(
            String baseFee,
            String pricePerKg,
            String surcharge,
            String weight,
            String expected
    ) {
        Tariff tariff = tariff(
                baseFee, pricePerKg, surcharge
        );

        BigDecimal result = calculator.charge(
                tariff, new BigDecimal(weight)
        );

        assertThat(result)
                .isEqualTo(new BigDecimal(expected));
    }

    // CC15: Decimal precision
    @Test
    void alwaysReturnsTwoDecimalPlaces() {
        Tariff tariff = tariff("5", "0", "0");

        BigDecimal result = calculator.charge(
                tariff, BigDecimal.ONE
        );

        assertThat(result)
                .isEqualTo(new BigDecimal("5.00"));

        assertThat(result.scale()).isEqualTo(2);
    }

    // CC16: Ensure rounding occurs after surcharge
    @Test
    void roundsAfterApplyingFuelSurcharge() {
        Tariff tariff = tariff("1.004", "0", "0.001");

        BigDecimal result = calculator.charge(
                tariff, BigDecimal.ONE
        );

        assertThat(result)
                .isEqualTo(new BigDecimal("1.01"));
    }
}
