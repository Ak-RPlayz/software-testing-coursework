
package de.campusshop.dispatch.repository;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ManifestKeysTest {

    @Test
    void generatesCorrectManifestArchiveKey() {

        String carrierId =
                "9c8b7a65-4d3e-4f21-9a0b-1c2d3e4f5a6b";

        String shipmentRef =
                "35664be1-a3c8-4de6-a822-5aa206f6f5c0";

        String result =
                ManifestKeys.keyFor(
                        carrierId, shipmentRef
                );

        assertThat(result).isEqualTo(
                "manifests/"
                        + carrierId
                        + "/"
                        + shipmentRef
                        + ".json"
        );
    }

    @Test
    void differentShipmentReferencesProduceDifferentKeys() {

        String first = ManifestKeys.keyFor(
                "carrier-1", "shipment-1"
        );

        String second = ManifestKeys.keyFor(
                "carrier-1", "shipment-2"
        );

        assertThat(first).isNotEqualTo(second);
    }

    @Test
    void differentCarriersProduceDifferentKeys() {

        String first = ManifestKeys.keyFor(
                "carrier-1", "shipment-1"
        );

        String second = ManifestKeys.keyFor(
                "carrier-2", "shipment-1"
        );

        assertThat(first).isNotEqualTo(second);
    }
}
