
package de.campusshop.dispatch.service;

import com.fasterxml.jackson.databind.ObjectMapper;

import de.campusshop.dispatch.exception.ManifestValidationException;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

class ManifestReaderTest {

    @Test
    void validationDescriptionsContainFieldAndMessage() {

        try (ValidatorFactory factory =
                     Validation.buildDefaultValidatorFactory()) {

            ObjectMapper mapper = new ObjectMapper()
                    .findAndRegisterModules();

            ManifestReader reader = new ManifestReader(
                    mapper,
                    factory.getValidator()
            );

            String json = """
                    {
                      "manifestNo": "",
                      "carrier": {
                        "carrierId": "9c8b7a65-4d3e-4f21-9a0b-1c2d3e4f5a6b",
                        "name": "Test Carrier",
                        "contactEmail": "not-an-email"
                      },
                      "dispatchDate": "2026-11-20",
                      "originWarehouse": "EDI-01",
                      "parcels": [
                        {
                          "tariffCode": "TRF-1",
                          "weightKg": 0
                        }
                      ]
                    }
                    """;

            ManifestValidationException exception =
                    catchThrowableOfType(
                            () -> reader.read(
                                    json.getBytes(
                                            StandardCharsets.UTF_8)),
                            ManifestValidationException.class
                    );

            assertThat(exception).isNotNull();

            assertThat(exception.violations())
                    .isNotEmpty()
                    .noneMatch(String::isBlank);

            assertThat(exception.violations())
                    .anyMatch(message ->
                            message.startsWith("manifestNo: "));

            assertThat(exception.violations())
                    .anyMatch(message ->
                            message.startsWith(
                                    "carrier.contactEmail: "));

            assertThat(exception.violations())
                    .anyMatch(message ->
                            message.startsWith(
                                    "parcels[0].weightKg: "));

            assertThat(exception.violations())
                    .isSorted();
        }
    }

    @Test
    void exceptionPreservesOriginalViolationList() {

        List<String> original = new ArrayList<>(
                List.of(
                        "manifestNo: must not be blank",
                        "weightKg: must be positive"
                )
        );

        ManifestValidationException exception =
                new ManifestValidationException(original);

        original.clear();

        assertThat(exception.violations())
                .containsExactly(
                        "manifestNo: must not be blank",
                        "weightKg: must be positive"
                );

        assertThatThrownBy(() ->
                exception.violations().clear()
        ).isInstanceOf(
                UnsupportedOperationException.class
        );

        assertThat(exception.getMessage())
                .isEqualTo("Manifest validation failed");
    }
}
