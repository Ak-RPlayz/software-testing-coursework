
package de.campusshop.dispatch.service;

import de.campusshop.dispatch.exception.ShipmentNotFoundException;
import de.campusshop.dispatch.mapper.ManifestMapper;
import de.campusshop.dispatch.model.ShipmentItem;
import de.campusshop.dispatch.model.ShipmentState;
import de.campusshop.dispatch.repository.ManifestArchive;
import de.campusshop.dispatch.repository.ShipmentRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ShipmentQueryServiceTest {

    private ShipmentRepository shipments;
    private ManifestArchive archive;
    private ShipmentQueryService service;

    private static final String REF =
            "35664be1-a3c8-4de6-a822-5aa206f6f5c0";

    private static final String KEY =
            "manifests/test-carrier/" + REF + ".json";

    @BeforeEach
    void setUp() {

        shipments = mock(ShipmentRepository.class);
        archive = mock(ManifestArchive.class);

        service = new ShipmentQueryService(
                shipments,
                archive,
                new ManifestMapper()
        );
    }

    private ShipmentItem item() {

        return new ShipmentItem(
                REF,
                "test-manifest",
                "test-carrier",
                LocalDate.parse("2026-11-20"),
                Instant.parse("2026-11-20T09:15:00Z"),
                ShipmentState.REGISTERED,
                1,
                new BigDecimal("8.25"),
                KEY
        );
    }

    @Test
    void deletionRemovesArchiveAndDatabaseRecord() {

        when(shipments.get(REF))
                .thenReturn(Optional.of(item()));

        service.delete(REF);

        InOrder order = inOrder(shipments, archive);

        order.verify(shipments).get(REF);
        order.verify(archive).remove(KEY);
        order.verify(shipments).remove(REF);
    }

    @Test
    void deletingUnknownShipmentThrowsCorrectException() {

        when(shipments.get(REF))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(REF))
                .isInstanceOf(ShipmentNotFoundException.class)
                .hasMessageContaining(REF);

        verifyNoInteractions(archive);

        verify(shipments, never())
                .remove(anyString());
    }

    @Test
    void retrievingMissingArchiveThrowsCorrectException() {

        when(shipments.get(REF))
                .thenReturn(Optional.of(item()));

        when(archive.fetch(KEY))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.manifest(REF))
                .isInstanceOf(ShipmentNotFoundException.class)
                .hasMessageContaining(REF);

        verify(archive).fetch(KEY);
    }

    @Test
    void archiveDeletionFailurePreservesDatabaseRecord() {

        when(shipments.get(REF))
                .thenReturn(Optional.of(item()));

        RuntimeException failure =
                new RuntimeException("Archive unavailable");

        doThrow(failure)
                .when(archive).remove(KEY);

        assertThatThrownBy(() -> service.delete(REF))
                .isSameAs(failure);

        verify(shipments, never())
                .remove(anyString());
    }
}
