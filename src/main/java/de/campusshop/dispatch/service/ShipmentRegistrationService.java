package de.campusshop.dispatch.service;

import de.campusshop.dispatch.client.TariffClient;
import de.campusshop.dispatch.dto.DispatchManifest;
import de.campusshop.dispatch.dto.ShipmentRecord;
import de.campusshop.dispatch.mapper.ManifestMapper;
import de.campusshop.dispatch.repository.ManifestArchive;
import de.campusshop.dispatch.repository.ShipmentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import de.campusshop.dispatch.dto.ParcelDto;
import de.campusshop.dispatch.exception.DuplicateManifestException;
import de.campusshop.dispatch.model.RatedParcel;
import de.campusshop.dispatch.model.ShipmentItem;
import de.campusshop.dispatch.model.ShipmentState;
import de.campusshop.dispatch.model.Tariff;

import java.time.Clock;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registers a validated manifest. Dependencies are wired for you through constructor injection.
 *
 * <p>TODO (student): implement {@link #register} in the order of CW2 spec §4.0 — duplicate check,
 * archive in S3, price every parcel, index in DynamoDB, and remove the archived object again if the
 * DynamoDB write fails.
 */
@Service
public class ShipmentRegistrationService {

    private static final Logger log = LoggerFactory.getLogger(ShipmentRegistrationService.class);

    private final ShipmentRepository shipments;
    private final ManifestArchive archive;
    private final TariffClient tariffClient;
    private final ChargeCalculator calculator;
    private final ManifestMapper mapper;
    private final Clock clock;
    private final Set<String> registrationsInProgress =
            ConcurrentHashMap.newKeySet();

    public ShipmentRegistrationService(ShipmentRepository shipments, ManifestArchive archive, TariffClient tariffClient,
                                       ChargeCalculator calculator, ManifestMapper mapper, Clock clock) {
        this.shipments = shipments;
        this.archive = archive;
        this.tariffClient = tariffClient;
        this.calculator = calculator;
        this.mapper = mapper;
        this.clock = clock;
    }

    /**
     * @param manifest    the parsed and validated manifest
     * @param rawManifest the request body exactly as received; this is what goes to S3
     */

    public ShipmentRecord register(
            DispatchManifest manifest,
            byte[] rawManifest
    ) {

        String manifestNo = manifest.manifestNo();

        if (!registrationsInProgress.add(manifestNo)) {

            log.debug(
                    "DUPLICATE_REJECTED manifestNo={} reason=in_progress",
                    manifestNo
            );

            throw new DuplicateManifestException(manifestNo);
        }

        try {

            return registerInternal(manifest, rawManifest);

        } finally {

            registrationsInProgress.remove(manifestNo);
        }
    }

    private ShipmentRecord registerInternal(
            DispatchManifest manifest,
            byte[] rawManifest
    ) {
        long registrationStart = System.nanoTime();

        log.debug("REGISTRATION_STARTED manifestNo={}",
                manifest.manifestNo());
        // Check for duplicate manifests
        if (shipments.manifestExists(manifest.manifestNo())) {
            log.debug("DUPLICATE_REJECTED manifestNo={}",
                    manifest.manifestNo());
            throw new DuplicateManifestException(manifest.manifestNo());
        }

        // Generate shipment reference and archive key
        String shipmentRef = UUID.randomUUID().toString();
        String carrierId = manifest.carrier().carrierId();

        String manifestKey = "manifests/" + carrierId + "/" + shipmentRef + ".json";

        // Archive the original manifest
        long archiveStart = System.nanoTime();

        archive.archive(manifestKey, rawManifest);

        log.debug(
                "ARCHIVE_COMPLETED shipmentRef={} bytes={} elapsedMs={}",
                shipmentRef,
                rawManifest.length,
                (System.nanoTime() - archiveStart) / 1_000_000.0
        );

        ShipmentRecord record;

        try {
            List<RatedParcel> ratedParcels = new ArrayList<>();
            BigDecimal totalCharge = new BigDecimal("0.00");

            int parcelNo = 1;
            int ratedCount = 0;
            int unratedCount = 0;
            long pricingStart = System.nanoTime();

            for (ParcelDto parcel : manifest.parcels()) {

                Optional<Tariff> tariffResult =
                        tariffClient.findTariff(parcel.tariffCode());

                if (tariffResult.isPresent()) {
                    ratedCount++;
                    Tariff tariff = tariffResult.get();
                    BigDecimal charge =
                            calculator.charge(tariff, parcel.weightKg());
                    ratedParcels.add(new RatedParcel(
                            parcelNo,
                            parcel.tariffCode(),
                            parcel.weightKg(),
                            tariff,
                            charge
                    ));
                    totalCharge = totalCharge.add(charge);

                } else {
                    unratedCount++;
                    ratedParcels.add(new RatedParcel(
                            parcelNo,
                            parcel.tariffCode(),
                            parcel.weightKg(),
                            null,
                            null
                    ));
                }

                parcelNo++;
            }
            log.debug(
                    "PRICING_COMPLETED shipmentRef={} rated={} unrated={} elapsedMs={}",
                    shipmentRef,
                    ratedCount,
                    unratedCount,
                    (System.nanoTime() - pricingStart) / 1_000_000.0
            );


            ShipmentItem item = new ShipmentItem(
                    shipmentRef,
                    manifest.manifestNo(),
                    carrierId,
                    manifest.dispatchDate(),
                    clock.instant(),
                    ShipmentState.REGISTERED,
                    ratedParcels.size(),
                    totalCharge,
                    manifestKey
            );


            record = mapper.toRecord(item, ratedParcels);
            long indexStart = System.nanoTime();

            shipments.put(item);

            log.debug(
                    "INDEX_COMPLETED shipmentRef={} elapsedMs={}",
                    shipmentRef,
                    (System.nanoTime() - indexStart) / 1_000_000.0
            );

        } catch (RuntimeException e) {
            log.error("Registration failed for shipment {}", shipmentRef, e);

            try {
                log.debug("CLEANUP_STARTED shipmentRef={}", shipmentRef);

                archive.remove(manifestKey);

                log.debug("CLEANUP_COMPLETED shipmentRef={}", shipmentRef);
            } catch (RuntimeException cleanupException) {
                log.error("Failed to remove manifest {}", manifestKey, cleanupException);
                e.addSuppressed(cleanupException);
            }

            throw e;
        }

        log.info("Registered shipment {} for manifest {}",
                shipmentRef, manifest.manifestNo());

        log.debug(
                "REGISTRATION_COMPLETED shipmentRef={} elapsedMs={}",
                shipmentRef,
                (System.nanoTime() - registrationStart) / 1_000_000.0
        );

        return record;
    }
}
