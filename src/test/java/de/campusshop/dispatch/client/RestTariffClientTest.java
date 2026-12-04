
package de.campusshop.dispatch.client;

import de.campusshop.dispatch.mapper.ManifestMapper;
import de.campusshop.dispatch.model.Tariff;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.net.SocketTimeoutException;
import java.net.ConnectException;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class RestTariffClientTest {

    private MockRestServiceServer server;
    private RestTariffClient client;

    private static final String BASE_URL =
            "http://tariff-test";

    private static final String TARIFF_URL =
            BASE_URL + "/tariffs/TRF-1";

    @BeforeEach
    void setUp() {

        RestClient.Builder builder =
                RestClient.builder().baseUrl(BASE_URL);

        server = MockRestServiceServer
                .bindTo(builder)
                .build();

        client = new RestTariffClient(
                builder.build(),
                new ManifestMapper()
        );
    }

    // TC01: Successful tariff lookup
    @Test
    void correctlyMapsSuccessfulTariffResponse() {

        server.expect(requestTo(TARIFF_URL))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {
                          "tariffCode": "TRF-1",
                          "serviceName": "Standard",
                          "baseFee": 4.50,
                          "pricePerKg": 1.20,
                          "fuelSurchargeRate": 0.10
                        }
                        """, MediaType.APPLICATION_JSON));

        Tariff result = client.findTariff("TRF-1")
                .orElseThrow();

        assertThat(result.code()).isEqualTo("TRF-1");

        assertThat(result.serviceName())
                .isEqualTo("Standard");

        assertThat(result.baseFee())
                .isEqualByComparingTo(
                        new BigDecimal("4.50"));

        assertThat(result.pricePerKg())
                .isEqualByComparingTo(
                        new BigDecimal("1.20"));

        assertThat(result.fuelSurchargeRate())
                .isEqualByComparingTo(
                        new BigDecimal("0.10"));

        server.verify();
    }

    // TC02-TC04: HTTP error partitions
    @ParameterizedTest
    @ValueSource(ints = {404, 500, 503})
    void returnsEmptyForHttpErrors(int statusCode) {

        server.expect(requestTo(TARIFF_URL))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(
                        HttpStatus.valueOf(statusCode)));

        assertThat(client.findTariff("TRF-1"))
                .isEmpty();

        server.verify();
    }

    // TC05: Empty response
    @Test
    void returnsEmptyForEmptyResponseBody() {

        server.expect(requestTo(TARIFF_URL))
                .andRespond(withSuccess());

        assertThat(client.findTariff("TRF-1"))
                .isEmpty();

        server.verify();
    }

    // TC06: Invalid JSON
    @Test
    void returnsEmptyForMalformedJson() {

        server.expect(requestTo(TARIFF_URL))
                .andRespond(withSuccess(
                        "{invalid json}",
                        MediaType.APPLICATION_JSON
                ));

        assertThat(client.findTariff("TRF-1"))
                .isEmpty();

        server.verify();
    }

    // TC07: Simulated socket timeout
    @Test
    void returnsEmptyWhenTariffServiceTimesOut() {

        server.expect(requestTo(TARIFF_URL))
                .andRespond(request -> {
                    throw new SocketTimeoutException(
                            "Simulated read timeout"
                    );
                });

        assertThat(client.findTariff("TRF-1"))
                .isEmpty();

        server.verify();
    }

    // TC08: Connection failure
    @Test
    void returnsEmptyWhenConnectionFails() {

        server.expect(requestTo(TARIFF_URL))
                .andRespond(request -> {
                    throw new ConnectException(
                            "Simulated connection refusal"
                    );
                });

        assertThat(client.findTariff("TRF-1"))
                .isEmpty();

        server.verify();
    }
}
