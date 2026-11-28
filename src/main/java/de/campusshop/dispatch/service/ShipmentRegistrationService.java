package de.campusshop.dispatch.service;

import de.campusshop.dispatch.client.TariffClient;
import de.campusshop.dispatch.dto.DispatchManifest;
import de.campusshop.dispatch.dto.ParcelDto;
import de.campusshop.dispatch.dto.ShipmentRecord;
import de.campusshop.dispatch.exception.DuplicateManifestException;
import de.campusshop.dispatch.mapper.ManifestMapper;
import de.campusshop.dispatch.model.*;
import de.campusshop.dispatch.repository.ManifestArchive;
import de.campusshop.dispatch.repository.ShipmentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Registers a validated manifest. Dependencies are wired for you through constructor injection.
 *
 * <p>TOD(student): implement {@link #register} in the order of CW2 spec §4.0 — duplicate check,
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
    public ShipmentRecord register(DispatchManifest manifest, byte[] rawManifest) {
        if (shipments.manifestExists(manifest.manifestNo())){
            log.error("Tried to register manifest {}, but it already exists", manifest.manifestNo());
            throw new DuplicateManifestException(manifest.manifestNo());
        }
        UUID shipmentRef = UUID.randomUUID();
        String manifestKey = "manifests/" + manifest.carrier().carrierId() + "/" + shipmentRef + ".json";
        try {
            archive.archive(manifestKey, rawManifest);
        } catch (Exception e) {
			throw new RuntimeException("s3 write failed");
		}

        List<RatedParcel> parcels = new java.util.ArrayList<>();
        int i = 0;
        for (ParcelDto parcelDto : manifest.parcels()){
            i++;
            Optional<Tariff> tariff = tariffClient.findTariff(parcelDto.tariffCode());
            parcels.add(new RatedParcel(
                    i,
                    parcelDto.tariffCode(),
                    parcelDto.weightKg(),
                    tariff.orElse(null),
                    tariff.isPresent()?calculator.charge(tariff.get(), parcelDto.weightKg()):null
            ));
        }

        ShipmentItem item = new ShipmentItem(
                shipmentRef.toString(),
                manifest.manifestNo(),
                manifest.carrier().carrierId(),
                manifest.dispatchDate(),
                clock.instant(),
                ShipmentState.REGISTERED,
                manifest.parcels().size(),
                parcels.stream()
                        .map(x -> x.charge()!=null?x.charge():BigDecimal.ZERO)
                        .reduce(BigDecimal.ZERO, BigDecimal::add),
				manifestKey
        );
        try {
            shipments.put(item);
            log.info("Successfully registered manifest {} and was given the key {}", manifest.manifestNo(), manifestKey);
            return mapper.toRecord(item, parcels);
        } catch (Exception e) {
            log.error("Managed to archive manifest {}, but the database write failed. Removing archive", manifest.manifestNo());
            archive.remove(manifestKey);
			throw new RuntimeException("Couldn't register manifest.");
		}
    }
}
