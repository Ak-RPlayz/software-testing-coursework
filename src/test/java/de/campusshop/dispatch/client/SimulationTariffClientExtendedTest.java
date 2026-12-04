
package de.campusshop.dispatch.client;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.*;

class SimulationTariffClientExtendedTest {

    private final SimulationTariffClient client =
            new SimulationTariffClient();

    // Valid catalogue boundaries
    @ParameterizedTest
    @ValueSource(strings = {
            "TRF-1",
            "TRF-2",
            "TRF-499",
            "TRF-500"
    })
    void acceptsValidCatalogueBoundaries(String code) {

        assertThat(client.findTariff(code))
                .isPresent()
                .hasValueSatisfying(tariff ->
                        assertThat(tariff.code())
                                .isEqualTo(code));
    }

    // Invalid catalogue boundaries and formats
    @ParameterizedTest
    @ValueSource(strings = {
            "TRF-0",
            "TRF-501",
            "TRF--1",
            "TRF-ABC",
            "TRF-",
            "",
            "TRF-2147483648",
            "TRF-999999999999999999999"
    })
    void returnsEmptyForInvalidTariffCodes(String code) {

        assertThat(client.findTariff(code))
                .isEmpty();
    }
}

