package de.campusshop.dispatch.service;

import de.campusshop.dispatch.model.Tariff;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class ChargeCalculatorTest {

    private final ChargeCalculator calculator = new ChargeCalculator();

    @Test
    void calculatesStandardParcelCharge() {

        Tariff tariff = new Tariff(
                "TRF-1",
                "Standard",
                new BigDecimal("4.50"),
                new BigDecimal("1.20"),
                new BigDecimal("0.10")
        );

        BigDecimal charge = calculator.charge(
                tariff, new BigDecimal("2.5")
        );

        assertThat(charge).isEqualByComparingTo("8.25");
    }

    @Test
    void calculatesExpressParcelCharge() {

        Tariff tariff = new Tariff(
                "TRF-2",
                "Express",
                new BigDecimal("6.00"),
                new BigDecimal("2.00"),
                new BigDecimal("0.15")
        );

        BigDecimal charge = calculator.charge(
                tariff, new BigDecimal("0.8")
        );

        assertThat(charge).isEqualByComparingTo("8.74");
    }

    @Test
    void roundsChargeHalfUp() {

        Tariff tariff = new Tariff(
                "TEST",
                "Test Service",
                new BigDecimal("1.00"),
                new BigDecimal("0.005"),
                BigDecimal.ZERO
        );

        BigDecimal charge = calculator.charge(
                tariff, BigDecimal.ONE
        );

        assertThat(charge).isEqualTo(new BigDecimal("1.01"));
    }

    @Test
    void calculatesChargeWithoutFuelSurcharge() {

        Tariff tariff = new Tariff(
                "TEST",
                "Test Service",
                new BigDecimal("4.00"),
                new BigDecimal("2.00"),
                BigDecimal.ZERO
        );

        BigDecimal charge = calculator.charge(
                tariff, new BigDecimal("3")
        );

        assertThat(charge).isEqualByComparingTo("10.00");
    }
}
