package de.campusshop.dispatch.service;

import de.campusshop.dispatch.client.TariffClient;
import de.campusshop.dispatch.dto.CarrierDto;
import de.campusshop.dispatch.dto.DispatchManifest;
import de.campusshop.dispatch.dto.ParcelDto;
import de.campusshop.dispatch.dto.ShipmentRecord;
import de.campusshop.dispatch.exception.DuplicateManifestException;
import de.campusshop.dispatch.mapper.ManifestMapper;
import de.campusshop.dispatch.model.*;
import de.campusshop.dispatch.repository.ManifestArchive;
import de.campusshop.dispatch.repository.ShipmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.jar.Manifest;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.mockito.ArgumentMatchers.*;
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

    @BeforeEach
    void setUp() {
        service = new ShipmentRegistrationService(shipments, archive, tariffClient, new ChargeCalculator(),
                new ManifestMapper(), clock);
    }

    @Test
    void registersArchivesAndIndexesAShipment() {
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

        service.register(tempMan, new byte[0]);
        verify(archive).archive(anyString(), any());
        verify(shipments).put(any(ShipmentItem.class));
    }

    @Test
    void unknownTariffLeavesTheParcelUnrated() {
        when(tariffClient.findTariff("321")).thenReturn(Optional.empty());
        Tariff tempTariff = new Tariff(
                "123",
                "superService",
                BigDecimal.TWO,
                BigDecimal.TEN,
                BigDecimal.ONE
        );
        when(tariffClient.findTariff("123")).thenReturn(Optional.of(tempTariff));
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
        ShipmentRecord record = service.register(tempMan, new byte[0]);

        assertThat(
                record.parcels().stream()
                        .filter(x -> x.parcelNo() == 2)
                        .findFirst().get()
                        .rating()
        ).isEqualByComparingTo(Rating.UNRATED);
        assertThat(record.totalCharge()).isEqualTo(BigDecimal.valueOf(244).setScale(2, RoundingMode.HALF_UP));
        assertThat(record.parcelCount()).isEqualTo(2);
    }

    @Test
    void duplicateManifestIsRejectedBeforeAnythingIsWritten() {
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

        when(shipments.manifestExists("321")).thenReturn(true);
        assertThrowsExactly(DuplicateManifestException.class, () -> {service.register(tempMan, new byte[0]);});
        verify(shipments, times(0)).put(any(ShipmentItem.class));
        verify(archive, times(0)).archive(anyString(), any());
    }

    @Test
    void failedIndexWriteRemovesTheArchivedManifest() {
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

        ArgumentCaptor<ShipmentItem> captor = ArgumentCaptor.forClass(ShipmentItem.class);
        doThrow(new RuntimeException()).when(shipments).put(any(ShipmentItem.class));
        assertThrows(RuntimeException.class, () -> service.register(tempMan, new byte[0]));
        verify(shipments).put(captor.capture());
        verify(archive).remove(captor.getValue().manifestKey());
    }
}
