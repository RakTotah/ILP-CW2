package de.campusshop.dispatch.mapper;

import de.campusshop.dispatch.dto.ParcelCharge;
import de.campusshop.dispatch.dto.ShipmentRecord;
import de.campusshop.dispatch.dto.ShipmentSummary;
import de.campusshop.dispatch.dto.TariffResponse;
import de.campusshop.dispatch.model.RatedParcel;
import de.campusshop.dispatch.model.ShipmentItem;
import de.campusshop.dispatch.model.Tariff;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Converts between the external tariff JSON, the internal model and the response DTOs.
 *
 * <p>TODO (student): implement the four methods — see CW2 spec §2.2 for the response shapes.
 */
@Component
public class ManifestMapper {

    /** External tariff JSON to the internal {@link Tariff}. */
    public Tariff toTariff(TariffResponse response) {
        // TODO: implement
        throw new UnsupportedOperationException("TODO: implement ManifestMapper.toTariff");
    }

    /** One priced parcel. For an UNRATED parcel all tariff fields and the charge are null. */
    public ParcelCharge toParcelCharge(RatedParcel parcel) {
        // TODO: implement
        throw new UnsupportedOperationException("TODO: implement ManifestMapper.toParcelCharge");
    }

    /** The full registration response: the stored item plus every priced parcel. */
    public ShipmentRecord toRecord(ShipmentItem item, List<RatedParcel> parcels) {
        // TODO: implement
        throw new UnsupportedOperationException("TODO: implement ManifestMapper.toRecord");
    }

    /** The stored item as returned by the read endpoints (no parcels). */
    public ShipmentSummary toSummary(ShipmentItem item) {
        // TODO: implement
        throw new UnsupportedOperationException("TODO: implement ManifestMapper.toSummary");
    }
}
