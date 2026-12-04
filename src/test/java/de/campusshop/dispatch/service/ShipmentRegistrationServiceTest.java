package de.campusshop.dispatch.service;

import de.campusshop.dispatch.client.TariffClient;
import de.campusshop.dispatch.mapper.ManifestMapper;
import de.campusshop.dispatch.repository.ManifestArchive;
import de.campusshop.dispatch.repository.ShipmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import de.campusshop.dispatch.dto.CarrierDto;
import de.campusshop.dispatch.dto.DispatchManifest;
import de.campusshop.dispatch.dto.ParcelDto;
import de.campusshop.dispatch.dto.ShipmentRecord;
import de.campusshop.dispatch.exception.DuplicateManifestException;
import de.campusshop.dispatch.model.Rating;
import de.campusshop.dispatch.model.ShipmentItem;
import de.campusshop.dispatch.model.ShipmentState;
import de.campusshop.dispatch.model.Tariff;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link ShipmentRegistrationService} with <b>mocked</b> repository, archive and
 * tariff client. Cover the success path, the UNRATED path, the duplicate path and the clean-up when
 * the DynamoDB write fails. The mocks are wired for you below.
 */
@ExtendWith(MockitoExtension.class)
class ShipmentRegistrationServiceTest {

    @Mock
    private ShipmentRepository shipments;
    @Mock
    private ManifestArchive archive;
    @Mock
    private TariffClient tariffClient;

    private ShipmentRegistrationService service;

    private final Clock clock = Clock.fixed(Instant.parse("2026-11-20T09:15:00Z"), ZoneOffset.UTC);

    private final String manifestNo =
            "4b1d2c3e-5f60-4a71-8b92-a3b4c5d6e7f8";

    private final String carrierId =
            "9c8b7a65-4d3e-4f21-9a0b-1c2d3e4f5a6b";

    @BeforeEach
    void setUp() {
        service = new ShipmentRegistrationService(shipments, archive, tariffClient, new ChargeCalculator(),
                new ManifestMapper(), clock);
    }

    private DispatchManifest createManifest() {
        return new DispatchManifest(
                manifestNo,
                new CarrierDto(
                        carrierId,
                        "Campus Couriers",
                        "ops@campus-couriers.example"
                ),
                LocalDate.parse("2026-11-20"),
                "EDI-01",
                List.of(
                        new ParcelDto("TRF-1", new BigDecimal("2.5")),
                        new ParcelDto("TRF-2", new BigDecimal("0.8"))
                )
        );
    }

    private byte[] rawManifest() {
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
                """.formatted(manifestNo, carrierId)
                .getBytes(StandardCharsets.UTF_8);
    }

    private Tariff standardTariff() {
        return new Tariff(
                "TRF-1",
                "Standard",
                new BigDecimal("4.50"),
                new BigDecimal("1.20"),
                new BigDecimal("0.10")
        );
    }

    private Tariff expressTariff() {
        return new Tariff(
                "TRF-2",
                "Express",
                new BigDecimal("6.00"),
                new BigDecimal("2.00"),
                new BigDecimal("0.15")
        );
    }

    @Test
    void registersArchivesAndIndexesAShipment() {
        byte[] raw = rawManifest();

        when(tariffClient.findTariff("TRF-1"))
                .thenReturn(Optional.of(standardTariff()));

        when(tariffClient.findTariff("TRF-2"))
                .thenReturn(Optional.of(expressTariff()));

        ShipmentRecord result = service.register(
                createManifest(), raw
        );

        assertThat(result.shipmentRef()).isNotBlank();
        assertThat(result.manifestNo()).isEqualTo(manifestNo);
        assertThat(result.carrierId()).isEqualTo(carrierId);
        assertThat(result.state()).isEqualTo(ShipmentState.REGISTERED);
        assertThat(result.registeredAt()).isEqualTo(clock.instant());
        assertThat(result.parcelCount()).isEqualTo(2);
        assertThat(result.totalCharge()).isEqualByComparingTo("16.99");
        assertThat(result.parcels()).hasSize(2);
        assertThat(result.parcels().get(0).charge())
                .isEqualByComparingTo("8.25");
        assertThat(result.parcels().get(1).charge())
                .isEqualByComparingTo("8.74");
        assertThat(result.parcels().get(0).rating())
                .isEqualTo(Rating.RATED);
        assertThat(result.parcels().get(1).rating())
                .isEqualTo(Rating.RATED);
        String expectedKey = "manifests/" + carrierId
                + "/" + result.shipmentRef() + ".json";
        assertThat(result.manifestKey()).isEqualTo(expectedKey);
        ArgumentCaptor<ShipmentItem> itemCaptor =
                ArgumentCaptor.forClass(ShipmentItem.class);
        InOrder order = inOrder(shipments, archive, tariffClient);

        order.verify(shipments).manifestExists(manifestNo);
        order.verify(archive).archive(eq(expectedKey), same(raw));
        order.verify(tariffClient).findTariff("TRF-1");
        order.verify(tariffClient).findTariff("TRF-2");
        order.verify(shipments).put(itemCaptor.capture());

        ShipmentItem storedItem = itemCaptor.getValue();

        assertThat(storedItem.shipmentRef())
                .isEqualTo(result.shipmentRef());
        assertThat(storedItem.totalCharge())
                .isEqualByComparingTo("16.99");
        assertThat(storedItem.manifestKey())
                .isEqualTo(expectedKey);
        verify(archive, never()).remove(anyString());
    }

    @Test
    void unknownTariffLeavesTheParcelUnrated() {
        when(tariffClient.findTariff("TRF-1"))
                .thenReturn(Optional.of(standardTariff()));

        when(tariffClient.findTariff("TRF-2"))
                .thenReturn(Optional.empty());

        ShipmentRecord result = service.register(
                createManifest(), rawManifest()
        );

        assertThat(result.parcelCount()).isEqualTo(2);
        assertThat(result.totalCharge()).isEqualByComparingTo("8.25");
        assertThat(result.parcels()).hasSize(2);

        var unratedParcel = result.parcels().get(1);

        assertThat(unratedParcel.rating()).isEqualTo(Rating.UNRATED);
        assertThat(unratedParcel.parcelNo()).isEqualTo(2);
        assertThat(unratedParcel.tariffCode()).isEqualTo("TRF-2");
        assertThat(unratedParcel.weightKg()).isEqualByComparingTo("0.8");
        assertThat(unratedParcel.serviceName()).isNull();
        assertThat(unratedParcel.baseFee()).isNull();
        assertThat(unratedParcel.pricePerKg()).isNull();
        assertThat(unratedParcel.fuelSurchargeRate()).isNull();
        assertThat(unratedParcel.charge()).isNull();
        verify(shipments).put(any(ShipmentItem.class));
    }

    @Test
    void duplicateManifestIsRejectedBeforeAnythingIsWritten() {
        when(shipments.manifestExists(manifestNo))
                .thenReturn(true);

        assertThatThrownBy(() ->
                service.register(createManifest(), rawManifest())
        ).isInstanceOf(DuplicateManifestException.class);

        verify(shipments).manifestExists(manifestNo);
        verify(shipments, never()).put(any(ShipmentItem.class));

        verifyNoInteractions(archive, tariffClient);
    }

    @Test
    void failedIndexWriteRemovesTheArchivedManifest() {
        byte[] raw = rawManifest();

        when(tariffClient.findTariff("TRF-1"))
                .thenReturn(Optional.of(standardTariff()));

        when(tariffClient.findTariff("TRF-2"))
                .thenReturn(Optional.of(expressTariff()));

        doThrow(new RuntimeException("DynamoDB unavailable"))
                .when(shipments).put(any(ShipmentItem.class));

        assertThatThrownBy(() ->
                service.register(createManifest(), raw)
        ).isInstanceOf(RuntimeException.class)
                .hasMessage("DynamoDB unavailable");

        ArgumentCaptor<String> keyCaptor =
                ArgumentCaptor.forClass(String.class);

        InOrder order = inOrder(archive, shipments);

        order.verify(shipments).manifestExists(manifestNo);

        order.verify(archive)
                .archive(keyCaptor.capture(), same(raw));

        order.verify(shipments).put(any(ShipmentItem.class));

        order.verify(archive).remove(keyCaptor.getValue());
    }
}
