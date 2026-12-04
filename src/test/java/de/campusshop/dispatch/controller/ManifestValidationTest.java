
package de.campusshop.dispatch.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "tariff-service.mode=simulation")
@ActiveProfiles("inmemory")
@AutoConfigureMockMvc
class ManifestValidationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    private ObjectNode validManifest() throws Exception {
        return (ObjectNode) mapper.readTree("""
                {
                  "manifestNo": "%s",
                  "carrier": {
                    "carrierId": "%s",
                    "name": "Test Carrier",
                    "contactEmail": "test@example.com"
                  },
                  "dispatchDate": "2026-11-20",
                  "originWarehouse": "EDI-01",
                  "parcels": [
                    {
                      "tariffCode": "TRF-1",
                      "weightKg": 2.5
                    }
                  ]
                }
                """.formatted(
                UUID.randomUUID(),
                UUID.randomUUID()
        ));
    }

    private void assertRejected(ObjectNode manifest)
            throws Exception {

        mvc.perform(post("/dispatch/manifests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(manifest.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode")
                        .value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.occurredAt").isNotEmpty())
                .andExpect(jsonPath("$.path")
                        .value("/dispatch/manifests"));
    }

    // Missing mandatory top-level fields
    @ParameterizedTest
    @ValueSource(strings = {
            "manifestNo",
            "carrier",
            "dispatchDate",
            "parcels"
    })
    void rejectsMissingRequiredFields(String field)
            throws Exception {

        ObjectNode manifest = validManifest();
        manifest.remove(field);

        assertRejected(manifest);
    }

    // Blank manifest numbers
    @ParameterizedTest
    @ValueSource(strings = {"", " ", "   "})
    void rejectsBlankManifestNumbers(String value)
            throws Exception {

        ObjectNode manifest = validManifest();
        manifest.put("manifestNo", value);

        assertRejected(manifest);
    }

    // Invalid email partitions
    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "invalid-email",
            "test@",
            "@example.com"
    })
    void rejectsInvalidEmails(String email)
            throws Exception {

        ObjectNode manifest = validManifest();

        ((ObjectNode) manifest.get("carrier"))
                .put("contactEmail", email);

        assertRejected(manifest);
    }

    // Invalid dates
    @ParameterizedTest
    @ValueSource(strings = {
            "not-a-date",
            "2026-13-01",
            "2026-02-30"
    })
    void rejectsInvalidDates(String date)
            throws Exception {

        ObjectNode manifest = validManifest();
        manifest.put("dispatchDate", date);

        assertRejected(manifest);
    }

    // Weight boundary values
    @ParameterizedTest
    @ValueSource(strings = {
            "-100", "-1", "-0.0001", "0"
    })
    void rejectsNonPositiveWeights(String weight)
            throws Exception {

        ObjectNode manifest = validManifest();

        ((ObjectNode) manifest.get("parcels").get(0))
                .put("weightKg",
                        new java.math.BigDecimal(weight));

        assertRejected(manifest);
    }

    @Test
    void acceptsSmallPositiveWeight() throws Exception {

        ObjectNode manifest = validManifest();

        ((ObjectNode) manifest.get("parcels").get(0))
                .put("weightKg",
                        new java.math.BigDecimal("0.0001"));

        mvc.perform(post("/dispatch/manifests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(manifest.toString()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.parcelCount").value(1));
    }

    @Test
    void rejectsMissingWeight() throws Exception {

        ObjectNode manifest = validManifest();

        ((ObjectNode) manifest.get("parcels").get(0))
                .remove("weightKg");

        assertRejected(manifest);
    }

    @Test
    void rejectsMissingTariffCode() throws Exception {

        ObjectNode manifest = validManifest();

        ((ObjectNode) manifest.get("parcels").get(0))
                .remove("tariffCode");

        assertRejected(manifest);
    }

    @Test
    void rejectsBlankTariffCode() throws Exception {

        ObjectNode manifest = validManifest();

        ((ObjectNode) manifest.get("parcels").get(0))
                .put("tariffCode", "");

        assertRejected(manifest);
    }

    @Test
    void rejectsEmptyParcelList() throws Exception {

        ObjectNode manifest = validManifest();
        manifest.putArray("parcels");

        assertRejected(manifest);
    }

    @Test
    void rejectsNullParcel() throws Exception {

        ObjectNode manifest = validManifest();
        manifest.putArray("parcels").addNull();

        assertRejected(manifest);
    }

    @Test
    void rejectsMissingCarrierId() throws Exception {

        ObjectNode manifest = validManifest();

        ((ObjectNode) manifest.get("carrier"))
                .remove("carrierId");

        assertRejected(manifest);
    }

    // Malformed JSON
    @ParameterizedTest
    @ValueSource(strings = {
            "{",
            "{broken json}",
            "{\"manifestNo\":"
    })
    void rejectsMalformedJson(String body)
            throws Exception {

        mvc.perform(post("/dispatch/manifests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode")
                        .value("MALFORMED_MANIFEST"));
    }

    // Specification-based UUID validation
    @Test
    void rejectsInvalidManifestUuid() throws Exception {

        ObjectNode manifest = validManifest();
        manifest.put("manifestNo", "not-a-uuid");

        assertRejected(manifest);
    }

    @Test
    void rejectsInvalidCarrierUuid() throws Exception {

        ObjectNode manifest = validManifest();

        ((ObjectNode) manifest.get("carrier"))
                .put("carrierId", "not-a-uuid");

        assertRejected(manifest);
    }

    @Test
    void rejectsNullManifest() throws Exception {

        mvc.perform(post("/dispatch/manifests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("null"))
                .andExpect(status().isBadRequest());
    }

    // Verify rejected requests do not create shipment records
    @Test
    void invalidManifestCreatesNoShipment()
            throws Exception {

        ObjectNode manifest = validManifest();

        String carrierId = manifest.get("carrier")
                .get("carrierId").asText();

        manifest.putArray("parcels");

        assertRejected(manifest);

        mvc.perform(get("/carriers/{carrierId}/shipments",
                        carrierId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}

