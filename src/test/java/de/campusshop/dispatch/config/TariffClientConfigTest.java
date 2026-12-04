
package de.campusshop.dispatch.config;

import org.junit.jupiter.api.Test;

import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClient;

import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class TariffClientConfigTest {

    @Test
    void configuresBaseUrlAndRequestTimeouts() {

        RestClient.Builder builder =
                mock(RestClient.Builder.class);

        RestClient expectedClient =
                mock(RestClient.class);

        when(builder.baseUrl(anyString()))
                .thenReturn(builder);

        when(builder.requestFactory(
                any(ClientHttpRequestFactory.class)))
                .thenReturn(builder);

        when(builder.build())
                .thenReturn(expectedClient);

        TariffServiceProperties properties =
                new TariffServiceProperties(
                        "rest",
                        "http://localhost:8082",
                        1500
                );

        TariffClientConfig config =
                new TariffClientConfig();

        RestClient actual =
                config.tariffRestClient(
                        builder, properties
                );

        assertThat(actual)
                .isSameAs(expectedClient);

        verify(builder)
                .baseUrl("http://localhost:8082");

        ArgumentCaptor<ClientHttpRequestFactory>
                captor = ArgumentCaptor.forClass(
                ClientHttpRequestFactory.class
        );

        verify(builder)
                .requestFactory(captor.capture());

        ClientHttpRequestFactory factory =
                captor.getValue();

        assertThat(factory).isInstanceOf(
                SimpleClientHttpRequestFactory.class
        );

        assertThat(
                ReflectionTestUtils.getField(
                        factory, "connectTimeout"
                )
        ).isEqualTo(1500);

        assertThat(
                ReflectionTestUtils.getField(
                        factory, "readTimeout"
                )
        ).isEqualTo(1500);

        verify(builder).build();
    }
}
