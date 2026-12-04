
package de.campusshop.dispatch.controller;

import de.campusshop.dispatch.dto.ProblemReport;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.HttpMediaTypeNotSupportedException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class ProblemReportAdviceTest {

    private ProblemReportAdvice advice;
    private MockHttpServletRequest request;

    private static final Instant NOW =
            Instant.parse("2026-11-20T09:15:00Z");

    @BeforeEach
    void setUp() {

        advice = new ProblemReportAdvice(
                Clock.fixed(NOW, ZoneOffset.UTC)
        );

        request = new MockHttpServletRequest(
                "POST",
                "/dispatch/manifests"
        );
    }

    @Test
    void unsupportedMethodProduces405ProblemReport() {

        var exception =
                new HttpRequestMethodNotSupportedException(
                        "PATCH"
                );

        ResponseEntity<ProblemReport> response =
                advice.rejected(exception, request);

        assertThat(response.getStatusCode())
                .isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);

        assertThat(response.getBody()).isNotNull();

        assertThat(response.getBody().errorCode())
                .isEqualTo("REQUEST_REJECTED");

        assertThat(response.getBody().detail())
                .contains("PATCH");
    }

    @Test
    void unsupportedMediaTypeProduces415ProblemReport() {

        var exception =
                new HttpMediaTypeNotSupportedException(
                        "Unsupported content type"
                );

        ResponseEntity<ProblemReport> response =
                advice.rejected(exception, request);

        assertThat(response.getStatusCode())
                .isEqualTo(
                        HttpStatus.UNSUPPORTED_MEDIA_TYPE
                );

        assertThat(response.getBody()).isNotNull();

        assertThat(response.getBody().errorCode())
                .isEqualTo("REQUEST_REJECTED");
    }

    @Test
    void unexpectedFailureProducesSafe500ProblemReport() {

        RuntimeException exception =
                new RuntimeException(
                        "Sensitive internal database details"
                );

        ResponseEntity<ProblemReport> response =
                advice.unexpected(exception, request);

        assertThat(response.getStatusCode())
                .isEqualTo(
                        HttpStatus.INTERNAL_SERVER_ERROR
                );

        assertThat(response.getBody()).isNotNull();

        assertThat(response.getBody().errorCode())
                .isEqualTo("INTERNAL_ERROR");

        assertThat(response.getBody().detail())
                .isEqualTo("Unexpected server error")
                .doesNotContain(
                        "Sensitive internal database details"
                );
    }
}
