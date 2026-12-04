
package de.campusshop.dispatch.service;

import de.campusshop.dispatch.model.Tariff;

import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;

import java.math.BigDecimal;
import java.math.BigInteger;

import static org.assertj.core.api.Assertions.assertThat;

class ChargeCalculatorPropertyTest {

    private final ChargeCalculator calculator =
            new ChargeCalculator();

    private Tariff tariff(
            int baseCents,
            int priceCents,
            int surchargePercent
    ) {
        return new Tariff(
                "PROPERTY-TEST",
                "Generated Tariff",
                BigDecimal.valueOf(baseCents, 2),
                BigDecimal.valueOf(priceCents, 2),
                BigDecimal.valueOf(surchargePercent, 2)
        );
    }

    // PB01: Non-negative charges
    @Property(tries = 500, seed = "20261204")
    void chargesAreNonNegative(
            @ForAll @IntRange(min = 0, max = 10000)
            int base,

            @ForAll @IntRange(min = 0, max = 5000)
            int price,

            @ForAll @IntRange(min = 0, max = 100)
            int surcharge,

            @ForAll @IntRange(min = 1, max = 100000)
            int weightGrams
    ) {

        BigDecimal result = calculator.charge(
                tariff(base, price, surcharge),
                BigDecimal.valueOf(weightGrams, 3)
        );

        assertThat(result)
                .isGreaterThanOrEqualTo(BigDecimal.ZERO);
    }

    // PB02: Weight monotonicity
    @Property(tries = 500, seed = "20261205")
    void increasingWeightCannotReduceCharge(
            @ForAll @IntRange(min = 0, max = 10000)
            int base,

            @ForAll @IntRange(min = 0, max = 5000)
            int price,

            @ForAll @IntRange(min = 0, max = 100)
            int surcharge,

            @ForAll @IntRange(min = 1, max = 100000)
            int weightGrams,

            @ForAll @IntRange(min = 1, max = 10000)
            int extraGrams
    ) {

        Tariff tariff = tariff(base, price, surcharge);

        BigDecimal original = calculator.charge(
                tariff,
                BigDecimal.valueOf(weightGrams, 3)
        );

        BigDecimal increased = calculator.charge(
                tariff,
                BigDecimal.valueOf(
                        weightGrams + extraGrams, 3)
        );

        assertThat(increased)
                .isGreaterThanOrEqualTo(original);
    }

    // PB03: Surcharge monotonicity
    @Property(tries = 500, seed = "20261206")
    void increasingSurchargeCannotReduceCharge(
            @ForAll @IntRange(min = 0, max = 10000)
            int base,

            @ForAll @IntRange(min = 0, max = 5000)
            int price,

            @ForAll @IntRange(min = 0, max = 50)
            int surcharge,

            @ForAll @IntRange(min = 1, max = 50)
            int increase,

            @ForAll @IntRange(min = 1, max = 100000)
            int weightGrams
    ) {

        BigDecimal weight =
                BigDecimal.valueOf(weightGrams, 3);

        BigDecimal original = calculator.charge(
                tariff(base, price, surcharge),
                weight
        );

        BigDecimal increased = calculator.charge(
                tariff(base, price, surcharge + increase),
                weight
        );

        assertThat(increased)
                .isGreaterThanOrEqualTo(original);
    }

    // PB04: Monetary precision
    @Property(tries = 500, seed = "20261207")
    void everyChargeHasTwoDecimalPlaces(
            @ForAll @IntRange(min = 0, max = 10000)
            int base,

            @ForAll @IntRange(min = 0, max = 5000)
            int price,

            @ForAll @IntRange(min = 0, max = 100)
            int surcharge,

            @ForAll @IntRange(min = 1, max = 100000)
            int weightGrams
    ) {

        BigDecimal result = calculator.charge(
                tariff(base, price, surcharge),
                BigDecimal.valueOf(weightGrams, 3)
        );

        assertThat(result.scale()).isEqualTo(2);
    }

    // PB05: Independent integer-based oracle
    @Property(tries = 500, seed = "20261208")
    void agreesWithIndependentPricingOracle(
            @ForAll @IntRange(min = 0, max = 10000)
            int base,

            @ForAll @IntRange(min = 0, max = 5000)
            int price,

            @ForAll @IntRange(min = 0, max = 100)
            int surcharge,

            @ForAll @IntRange(min = 1, max = 100000)
            int weightGrams
    ) {

        BigInteger numerator =
                BigInteger.valueOf(base)
                        .multiply(BigInteger.valueOf(1000))
                        .add(
                                BigInteger.valueOf(price)
                                        .multiply(
                                                BigInteger.valueOf(
                                                        weightGrams))
                        )
                        .multiply(
                                BigInteger.valueOf(100L + surcharge)
                        );

        BigInteger denominator =
                BigInteger.valueOf(100000);

        // Half-up rounding for non-negative values
        BigInteger expectedCents = numerator
                .add(denominator.divide(
                        BigInteger.valueOf(2)))
                .divide(denominator);

        BigDecimal expected =
                new BigDecimal(expectedCents, 2);

        BigDecimal actual = calculator.charge(
                tariff(base, price, surcharge),
                BigDecimal.valueOf(weightGrams, 3)
        );

        assertThat(actual).isEqualTo(expected);
    }
}
