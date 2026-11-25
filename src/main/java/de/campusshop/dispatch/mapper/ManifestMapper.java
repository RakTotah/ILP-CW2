package de.campusshop.dispatch.mapper;

import de.campusshop.dispatch.dto.ParcelCharge;
import de.campusshop.dispatch.dto.ShipmentRecord;
import de.campusshop.dispatch.dto.ShipmentSummary;
import de.campusshop.dispatch.dto.TariffResponse;
import de.campusshop.dispatch.model.*;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Converts between the external tariff JSON, the internal model and the response DTOs.
 *
 * <p>TOD(student): implement the four methods — see CW2 spec §2.2 for the response shapes.
 */
@Component
public class ManifestMapper {

    public ShipmentItem mapToItem(Map<String, AttributeValue> response){
        for (String key : response.keySet()){
            System.out.printf("%s: %s%n", key, response.get(key).s());
        }
        return new ShipmentItem(
                response.get("shipmentRef").s(),
                response.get("manifestNo").s(),
                response.get("carrierId").s(),
                LocalDate.parse(response.get("dispatchDate").s()),
                Instant.parse(response.get("registeredAt").s()),
                ShipmentState.REGISTERED,
        Integer.parseInt(response.get("parcelCount").n()),
        new BigDecimal(response.get("totalCharge").n()),
        response.get("manifestKey").s()
        );
    }

    /** External tariff JSON to the internal {@link Tariff}. */
    public Tariff toTariff(TariffResponse response) {
        return new Tariff(
                response.tariffCode(),
                response.serviceName(),
                response.baseFee(),
                response.pricePerKg(),
                response.fuelSurchargeRate()
        );
    }

    /** One priced parcel. For an UNRATED parcel all tariff fields and the charge are null. */
    public ParcelCharge toParcelCharge(RatedParcel parcel) {
        if (parcel.rating() == Rating.UNRATED){
            return new ParcelCharge(
                    parcel.parcelNo(),
                    null,
                    null,
                    parcel.weightKg(),
                    null,
                    null,
                    null,
                    null,
                    parcel.rating()
            );
        }
        return new ParcelCharge(
                parcel.parcelNo(),
                parcel.tariffCode(),
                parcel.tariff().serviceName(),
                parcel.weightKg(),
                parcel.tariff().baseFee(),
                parcel.tariff().pricePerKg(),
                parcel.tariff().fuelSurchargeRate(),
                parcel.charge(),
                parcel.rating()
        );
    }

    /** The full registration response: the stored item plus every priced parcel. */
    public ShipmentRecord toRecord(ShipmentItem item, List<RatedParcel> parcels) {
        // TODO Unsure
        return new ShipmentRecord(
                item.shipmentRef(),
                item.manifestNo(),
                item.carrierId(),
                item.dispatchDate(),
                item.registeredAt(),
                item.state(),
                parcels.size(),
                parcels.stream().filter(x -> x.rating() == Rating.RATED)
                        .map(RatedParcel::charge).reduce(BigDecimal.ZERO, BigDecimal::add),
                item.manifestKey(),
                parcels.stream().map(this::toParcelCharge).toList()
        );
    }

    /** The stored item as returned by the read endpoints (no parcels). */
    public ShipmentSummary toSummary(ShipmentItem item) {
        return new ShipmentSummary(
                item.shipmentRef(),
                item.manifestNo(),
                item.carrierId(),
                item.dispatchDate(),
                item.registeredAt(),
                item.state(),
                item.parcelCount(),
                item.totalCharge(),
                item.manifestKey()
        );
    }
}
