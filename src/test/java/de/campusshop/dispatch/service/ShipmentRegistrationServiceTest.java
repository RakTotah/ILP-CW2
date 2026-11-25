package de.campusshop.dispatch.service;

import de.campusshop.dispatch.client.TariffClient;
import de.campusshop.dispatch.dto.CarrierDto;
import de.campusshop.dispatch.dto.DispatchManifest;
import de.campusshop.dispatch.dto.ParcelDto;
import de.campusshop.dispatch.mapper.ManifestMapper;
import de.campusshop.dispatch.model.RatedParcel;
import de.campusshop.dispatch.model.Rating;
import de.campusshop.dispatch.model.ShipmentItem;
import de.campusshop.dispatch.model.Tariff;
import de.campusshop.dispatch.repository.ManifestArchive;
import de.campusshop.dispatch.repository.ShipmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.jar.Manifest;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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

    @BeforeEach
    void setUp() {
        service = new ShipmentRegistrationService(shipments, archive, tariffClient, new ChargeCalculator(),
                new ManifestMapper(), clock);
    }

    @Test
    void registersArchivesAndIndexesAShipment() {
        // TODO: stub tariffClient.findTariff(...), call register(...), assert the charges, the total and
        //       that archive.archive(...) and shipments.put(...) were called
        Tariff tempTariff = new Tariff(
                "123",
                "superService",
                BigDecimal.TEN,
                BigDecimal.TWO,
                BigDecimal.ONE
        );
        when(tariffClient.findTariff("123")).thenReturn(Optional.of(tempTariff));

        tempTariff = new Tariff(
                "321",
                "superService",
                BigDecimal.TWO,
                BigDecimal.TEN,
                BigDecimal.ONE
        );
        when(tariffClient.findTariff("321")).thenReturn(Optional.of(tempTariff));

        DispatchManifest tempMan = new DispatchManifest(
                "321",
                new CarrierDto(
                        "carrier123",
                        "superService",
                        "carrier123@carried.com"
                ),
                LocalDate.now(),
                "randomWarehouse",
                List.of(
                        new ParcelDto(
                               "123",
                               BigDecimal.valueOf(12)
                        ),
                        new ParcelDto(
                                "321",
                                BigDecimal.TEN
                        )
                )
        );

//        assertThat()
        service.register(tempMan, new byte[0]);
        verify(archive).archive(anyString(), any());
        verify(shipments).put(any(ShipmentItem.class));
    }

    @Test
    void unknownTariffLeavesTheParcelUnrated() {
        // TODO: make tariffClient.findTariff(...) return Optional.empty() for one parcel and assert it is
        //       UNRATED, still counted in parcelCount and left out of totalCharge
        when(tariffClient.findTariff("321")).thenReturn(Optional.empty());
        RatedParcel parcel = new RatedParcel(
                1234,
                "321",
                BigDecimal.valueOf(23),
                tariffClient.findTariff("321").orElse(null),
                null
        );
        assertThat(parcel.rating()).isEqualByComparingTo(Rating.UNRATED);
    }

    @Test
    @Disabled("TODO: implement")
    void duplicateManifestIsRejectedBeforeAnythingIsWritten() {
        // TODO: stub shipments.manifestExists(...) = true, expect DuplicateManifestException and verify
        //       that nothing was archived or put
    }

    @Test
    @Disabled("TODO: implement")
    void failedIndexWriteRemovesTheArchivedManifest() {
        // TODO: make shipments.put(...) throw and verify archive.remove(...) with the archived key
    }
}
