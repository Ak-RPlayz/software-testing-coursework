package de.campusshop.dispatch.controller;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.UUID;
import java.nio.charset.StandardCharsets;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Drives the whole API in-process with the {@code inmemory} profile (in-memory S3 and DynamoDB
 * replacements) and simulated tariffs, so no Docker is needed.
 */
@SpringBootTest(properties = "tariff-service.mode=simulation")
@ActiveProfiles("inmemory")
@AutoConfigureMockMvc
class ShipmentApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String createManifest(String manifestNo, String carrierId) {

        return """
                {
                  "manifestNo": "%s",
                  "carrier": {
                    "carrierId": "%s",
                    "name": "Campus Couriers",
                    "contactEmail": "ops@campus-couriers.example"
                  },
                  "dispatchDate": "2026-11-20",
                  "originWarehouse": "EDI-01",
                  "parcels": [
                    {"tariffCode": "TRF-1", "weightKg": 2.5},
                    {"tariffCode": "TRF-2", "weightKg": 0.8}
                  ],
                  "carrierInternalNotes": "Preserve this field"
                }
                """.formatted(manifestNo, carrierId);
    }

    @Test
    void healthIsUp() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void registerReadListAndDelete() throws Exception {
        String manifestNo = UUID.randomUUID().toString();
        String carrierId = UUID.randomUUID().toString();

        String manifest = createManifest(manifestNo, carrierId);

        String response = mvc.perform(post("/dispatch/manifests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(manifest))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.manifestNo").value(manifestNo))
                .andExpect(jsonPath("$.carrierId").value(carrierId))
                .andExpect(jsonPath("$.state").value("REGISTERED"))
                .andExpect(jsonPath("$.parcelCount").value(2))
                .andExpect(jsonPath("$.totalCharge").value(16.99))
                .andExpect(jsonPath("$.parcels[0].charge").value(8.25))
                .andExpect(jsonPath("$.parcels[1].charge").value(8.74))
                .andExpect(jsonPath("$.parcels[0].rating").value("RATED"))
                .andExpect(jsonPath("$.parcels[1].rating").value("RATED"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String shipmentRef = objectMapper.readTree(response)
                .get("shipmentRef").asText();

        String manifestKey = "manifests/" + carrierId
                + "/" + shipmentRef + ".json";

        mvc.perform(get("/shipments/{shipmentRef}", shipmentRef))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shipmentRef").value(shipmentRef))
                .andExpect(jsonPath("$.manifestNo").value(manifestNo))
                .andExpect(jsonPath("$.manifestKey").value(manifestKey))
                .andExpect(jsonPath("$.totalCharge").value(16.99))
                .andExpect(jsonPath("$.parcels").doesNotExist());

        mvc.perform(get("/shipments/{shipmentRef}/manifest", shipmentRef))
                .andExpect(status().isOk())
                .andExpect(content().bytes(
                        manifest.getBytes(StandardCharsets.UTF_8)))
                .andExpect(jsonPath("$.carrierInternalNotes")
                        .value("Preserve this field"));

        mvc.perform(get("/carriers/{carrierId}/shipments", carrierId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].shipmentRef").value(shipmentRef));

        mvc.perform(delete("/shipments/{shipmentRef}", shipmentRef))
                .andExpect(status().isNoContent());

        mvc.perform(get("/shipments/{shipmentRef}", shipmentRef))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode")
                        .value("SHIPMENT_NOT_FOUND"));

        mvc.perform(get("/shipments/{shipmentRef}/manifest", shipmentRef))
                .andExpect(status().isNotFound());

        mvc.perform(get("/carriers/{carrierId}/shipments", carrierId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void invalidManifestsAreRejected() throws Exception {
        String manifestNo = UUID.randomUUID().toString();
        String carrierId = UUID.randomUUID().toString();

        String validManifest = createManifest(manifestNo, carrierId);

        String missingCarrierId = validManifest.replace(
                "\"carrierId\": \"" + carrierId + "\",", ""
        );

        String invalidEmail = validManifest.replace(
                "ops@campus-couriers.example", "invalid-email"
        );

        String emptyParcels = validManifest.replace(
                """
                [
                    {"tariffCode": "TRF-1", "weightKg": 2.5},
                    {"tariffCode": "TRF-2", "weightKg": 0.8}
                  ]""",
                "[]"
        );

        // Zero parcel weight
        String zeroWeight = validManifest.replace(
                "\"weightKg\": 2.5", "\"weightKg\": 0"
        );

        String negativeWeight = validManifest.replace(
                "\"weightKg\": 2.5", "\"weightKg\": -1"
        );

        assertInvalidManifest(missingCarrierId);
        assertInvalidManifest(invalidEmail);

        var emptyManifestNode = objectMapper.readTree(validManifest);
        ((com.fasterxml.jackson.databind.node.ObjectNode) emptyManifestNode)
                .putArray("parcels");

        assertInvalidManifest(emptyManifestNode.toString());

        assertInvalidManifest(zeroWeight);
        assertInvalidManifest(negativeWeight);

        mvc.perform(get("/carriers/{carrierId}/shipments", carrierId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test

    void duplicateManifestIsAConflict() throws Exception {
        String manifestNo = UUID.randomUUID().toString();
        String carrierId = UUID.randomUUID().toString();

        String manifest = createManifest(manifestNo, carrierId);

        mvc.perform(post("/dispatch/manifests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(manifest))
                .andExpect(status().isCreated());

        mvc.perform(post("/dispatch/manifests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(manifest))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode")
                        .value("DUPLICATE_MANIFEST"));

        mvc.perform(get("/carriers/{carrierId}/shipments", carrierId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    private void assertInvalidManifest(String manifest) throws Exception {

        mvc.perform(post("/dispatch/manifests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(manifest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode")
                        .value("VALIDATION_FAILED"));
    }
}
