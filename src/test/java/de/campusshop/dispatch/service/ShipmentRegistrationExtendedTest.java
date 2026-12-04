
package de.campusshop.dispatch.service;

import de.campusshop.dispatch.client.TariffClient;
import de.campusshop.dispatch.dto.*;
import de.campusshop.dispatch.exception.DuplicateManifestException;
import de.campusshop.dispatch.mapper.ManifestMapper;
import de.campusshop.dispatch.model.*;
import de.campusshop.dispatch.repository.ManifestArchive;
import de.campusshop.dispatch.repository.ShipmentRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.junit.jupiter.api.extension.ExtendWith;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(OutputCaptureExtension.class)
class ShipmentRegistrationExtendedTest {

    private ShipmentRepository shipments;
    private ManifestArchive archive;
    private TariffClient tariffClient;
    private ShipmentRegistrationService service;

    private static final String MANIFEST =
            "4b1d2c3e-5f60-4a71-8b92-a3b4c5d6e7f8";

    private static final String CARRIER =
            "9c8b7a65-4d3e-4f21-9a0b-1c2d3e4f5a6b";

    private final Clock clock = Clock.fixed(
            Instant.parse("2026-11-20T09:15:00Z"),
            ZoneOffset.UTC
    );

    @BeforeEach
    void setUp() {

        shipments = mock(ShipmentRepository.class);
        archive = mock(ManifestArchive.class);
        tariffClient = mock(TariffClient.class);

        service = new ShipmentRegistrationService(
                shipments,
                archive,
                tariffClient,
                new ChargeCalculator(),
                new ManifestMapper(),
                clock
        );
    }

    private DispatchManifest manifest(
            String firstCode,
            String secondCode
    ) {
        return new DispatchManifest(
                MANIFEST,
                new CarrierDto(
                        CARRIER,
                        "Test Carrier",
                        "test@example.com"
                ),
                LocalDate.parse("2026-11-20"),
                "EDI-01",
                List.of(
                        new ParcelDto(
                                firstCode,
                                new BigDecimal("2.5")
                        ),
                        new ParcelDto(
                                secondCode,
                                new BigDecimal("0.8")
                        )
                )
        );
    }

    private byte[] rawManifest() {
        return "{\"test\":\"original bytes\"}"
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


    private double extractElapsedTime(
            String output,
            String event
    ) {

        Pattern pattern = Pattern.compile(
                Pattern.quote(event)
                        + "[^\\r\\n]*elapsedMs=([^\\s]+)"
        );

        Matcher matcher = pattern.matcher(output);

        assertThat(matcher.find())
                .as("Timing recorded for " + event)
                .isTrue();

        return Double.parseDouble(matcher.group(1));
    }

    @Test
    void recordsValidElapsedTimesForRegistrationStages(
            CapturedOutput output
    ) {

        // Introduce a measurable delay into archival
        doAnswer(invocation -> {
            Thread.sleep(30);
            return null;
        }).when(archive)
                .archive(anyString(), any(byte[].class));

        // Introduce measurable delays into pricing
        when(tariffClient.findTariff(anyString()))
                .thenAnswer(invocation -> {
                    Thread.sleep(30);
                    return Optional.of(standardTariff());
                });

        // Introduce a measurable delay into indexing
        doAnswer(invocation -> {
            Thread.sleep(30);
            return null;
        }).when(shipments)
                .put(any(ShipmentItem.class));

        service.register(
                manifest("TRF-1", "TRF-1"),
                rawManifest()
        );

        String logs = output.getAll();

        double archiveMs = extractElapsedTime(
                logs, "ARCHIVE_COMPLETED"
        );

        double pricingMs = extractElapsedTime(
                logs, "PRICING_COMPLETED"
        );

        double indexMs = extractElapsedTime(
                logs, "INDEX_COMPLETED"
        );

        double totalMs = extractElapsedTime(
                logs, "REGISTRATION_COMPLETED"
        );

        // Verify reasonable timing values in milliseconds

        assertThat(archiveMs)
                .isBetween(20.0, 10000.0);

        assertThat(pricingMs)
                .isBetween(40.0, 10000.0);

        assertThat(indexMs)
                .isBetween(20.0, 10000.0);

        assertThat(totalMs)
                .isBetween(80.0, 30000.0);

        // Overall registration must include individual stages

        assertThat(totalMs)
                .isGreaterThanOrEqualTo(archiveMs);

        assertThat(totalMs)
                .isGreaterThanOrEqualTo(pricingMs);

        assertThat(totalMs)
                .isGreaterThanOrEqualTo(indexMs);

        assertThat(totalMs + 0.001)
                .isGreaterThanOrEqualTo(
                        archiveMs + pricingMs + indexMs
                );
    }


    // SR05: All parcels unrated
    @Test
    void registersShipmentWhenAllParcelsAreUnrated() {

        when(tariffClient.findTariff(anyString()))
                .thenReturn(Optional.empty());

        ShipmentRecord result = service.register(
                manifest("UNKNOWN-1", "UNKNOWN-2"),
                rawManifest()
        );

        assertThat(result.state())
                .isEqualTo(ShipmentState.REGISTERED);

        assertThat(result.parcelCount()).isEqualTo(2);

        assertThat(result.totalCharge())
                .isEqualByComparingTo("0.00");

        assertThat(result.parcels()).hasSize(2);

        assertThat(result.parcels())
                .allSatisfy(parcel -> {

                    assertThat(parcel.rating())
                            .isEqualTo(Rating.UNRATED);

                    assertThat(parcel.serviceName()).isNull();
                    assertThat(parcel.baseFee()).isNull();
                    assertThat(parcel.pricePerKg()).isNull();
                    assertThat(parcel.fuelSurchargeRate())
                            .isNull();
                    assertThat(parcel.charge()).isNull();
                });

        verify(shipments).put(argThat(item ->
                item.parcelCount() == 2 &&
                        item.totalCharge().compareTo(
                                BigDecimal.ZERO) == 0
        ));

        verify(archive, never()).remove(anyString());
    }

    // SR06: First parcel unrated, second rated
    @Test
    void preservesParcelOrderWhenFirstTariffIsUnknown() {

        when(tariffClient.findTariff("UNKNOWN"))
                .thenReturn(Optional.empty());

        when(tariffClient.findTariff("TRF-2"))
                .thenReturn(Optional.of(expressTariff()));

        ShipmentRecord result = service.register(
                manifest("UNKNOWN", "TRF-2"),
                rawManifest()
        );

        assertThat(result.parcelCount()).isEqualTo(2);

        assertThat(result.totalCharge())
                .isEqualByComparingTo("8.74");

        var first = result.parcels().get(0);
        var second = result.parcels().get(1);

        assertThat(first.parcelNo()).isEqualTo(1);
        assertThat(first.tariffCode()).isEqualTo("UNKNOWN");
        assertThat(first.rating()).isEqualTo(Rating.UNRATED);
        assertThat(first.weightKg())
                .isEqualByComparingTo("2.5");

        assertThat(second.parcelNo()).isEqualTo(2);
        assertThat(second.tariffCode()).isEqualTo("TRF-2");
        assertThat(second.rating()).isEqualTo(Rating.RATED);
        assertThat(second.charge())
                .isEqualByComparingTo("8.74");
    }

    // SR07: Archive failure
    @Test
    void archiveFailurePreventsPricingAndIndexing() {

        RuntimeException failure =
                new RuntimeException("S3 unavailable");

        doThrow(failure).when(archive)
                .archive(anyString(), any(byte[].class));

        assertThatThrownBy(() -> service.register(
                manifest("TRF-1", "TRF-2"),
                rawManifest()
        )).isSameAs(failure);

        verifyNoInteractions(tariffClient);

        verify(shipments, never())
                .put(any(ShipmentItem.class));
    }

    // SR08: Secondary cleanup failure
    @Test
    void preservesOriginalExceptionWhenCleanupAlsoFails() {

        RuntimeException databaseFailure =
                new RuntimeException("DynamoDB unavailable");

        RuntimeException cleanupFailure =
                new RuntimeException("S3 cleanup failed");

        when(tariffClient.findTariff(anyString()))
                .thenReturn(Optional.empty());

        doThrow(databaseFailure).when(shipments)
                .put(any(ShipmentItem.class));

        doThrow(cleanupFailure).when(archive)
                .remove(anyString());

        Throwable thrown = catchThrowable(() ->
                service.register(
                        manifest("TRF-1", "TRF-2"),
                        rawManifest()
                )
        );

        assertThat(thrown).isSameAs(databaseFailure);

        assertThat(thrown.getSuppressed())
                .containsExactly(cleanupFailure);

        verify(archive).remove(anyString());
    }

    // SR09: One tariff lookup per parcel
    @Test
    void looksUpRepeatedTariffCodeOncePerParcel() {

        when(tariffClient.findTariff("TRF-1"))
                .thenReturn(Optional.of(standardTariff()));

        ShipmentRecord result = service.register(
                manifest("TRF-1", "TRF-1"),
                rawManifest()
        );

        verify(tariffClient, times(2))
                .findTariff("TRF-1");

        verifyNoMoreInteractions(tariffClient);

        assertThat(result.parcelCount()).isEqualTo(2);

        assertThat(result.totalCharge())
                .isEqualByComparingTo("14.26");
    }

    // SR10: Successful instrumentation
    @Test
    void recordsSuccessfulRegistrationStages(
            CapturedOutput output
    ) {

        when(tariffClient.findTariff("TRF-1"))
                .thenReturn(Optional.of(standardTariff()));

        when(tariffClient.findTariff("TRF-2"))
                .thenReturn(Optional.empty());

        ShipmentRecord result = service.register(
                manifest("TRF-1", "TRF-2"),
                rawManifest()
        );

        assertThat(output.getAll())
                .containsSubsequence(
                        "REGISTRATION_STARTED",
                        "ARCHIVE_COMPLETED",
                        "PRICING_COMPLETED",
                        "INDEX_COMPLETED",
                        "REGISTRATION_COMPLETED"
                )
                .contains("rated=1 unrated=1")
                .contains(result.shipmentRef())
                .doesNotContain("CLEANUP_STARTED");
    }

    // SR11: Duplicate instrumentation
    @Test
    void recordsDuplicateWithoutCompletionEvents(
            CapturedOutput output
    ) {

        when(shipments.manifestExists(MANIFEST))
                .thenReturn(true);

        assertThatThrownBy(() -> service.register(
                manifest("TRF-1", "TRF-2"),
                rawManifest()
        )).isInstanceOf(DuplicateManifestException.class);

        assertThat(output.getAll())
                .containsSubsequence(
                        "REGISTRATION_STARTED",
                        "DUPLICATE_REJECTED"
                )
                .doesNotContain(
                        "ARCHIVE_COMPLETED",
                        "INDEX_COMPLETED",
                        "REGISTRATION_COMPLETED"
                );
    }

    // SR12: Failure recovery instrumentation
    @Test
    void recordsCleanupAfterDatabaseFailure(
            CapturedOutput output
    ) {

        when(tariffClient.findTariff(anyString()))
                .thenReturn(Optional.empty());

        doThrow(new RuntimeException("DynamoDB unavailable"))
                .when(shipments)
                .put(any(ShipmentItem.class));

        assertThatThrownBy(() -> service.register(
                manifest("TRF-1", "TRF-2"),
                rawManifest()
        )).hasMessage("DynamoDB unavailable");

        assertThat(output.getAll())
                .containsSubsequence(
                        "ARCHIVE_COMPLETED",
                        "PRICING_COMPLETED",
                        "CLEANUP_STARTED",
                        "CLEANUP_COMPLETED"
                )
                .doesNotContain(
                        "INDEX_COMPLETED",
                        "REGISTRATION_COMPLETED"
                );

        verify(archive).remove(anyString());
    }
}
