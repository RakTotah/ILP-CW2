package de.campusshop.dispatch.service;

import de.campusshop.dispatch.dto.ShipmentSummary;
import de.campusshop.dispatch.exception.ShipmentNotFoundException;
import de.campusshop.dispatch.mapper.ManifestMapper;
import de.campusshop.dispatch.model.ShipmentItem;
import de.campusshop.dispatch.repository.ManifestArchive;
import de.campusshop.dispatch.repository.ShipmentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Read and delete operations on registered shipments. Unknown shipments end in
 * {@code ShipmentNotFoundException} (404).
 *
 * <p>TOD(student): implement the four methods and document your deletion policy here — see
 * CW2 spec §2.1.
 * // TODO: Double-check deletion policy
 * Deletion policy: Since the manifest is only accessed through existing (non-deleted) shipment items, such manifests will never be accessed if those items are deleted, meaning that there is no loss of functionality if they are retained.
 */
@Service
public class ShipmentQueryService {

    private static final Logger log = LoggerFactory.getLogger(ShipmentQueryService.class);

    private final ShipmentRepository shipments;
    private final ManifestArchive archive;
    private final ManifestMapper mapper;

    public ShipmentQueryService(ShipmentRepository shipments, ManifestArchive archive, ManifestMapper mapper) {
        this.shipments = shipments;
        this.archive = archive;
        this.mapper = mapper;
    }

    public ShipmentSummary find(String shipmentRef) {
        return mapper.toSummary(shipments.get(shipmentRef).orElseThrow(() -> new ShipmentNotFoundException(String.format("No shipment reference number of %s exists", shipmentRef))));
    }

    /** Oldest dispatchDate first. */
    public List<ShipmentSummary> listByCarrier(String carrierId) {
        List<ShipmentItem> temp = shipments.listByCarrier(carrierId);
        temp.sort(Comparator.comparing(ShipmentItem::dispatchDate));
        return temp.stream().map(mapper::toSummary).toList();
    }

    /** The archived manifest bytes. */
    public byte[] manifest(String shipmentRef) {
        ShipmentItem tempItem = shipments.get(shipmentRef).orElseThrow(() -> new ShipmentNotFoundException(String.format("No shipment reference number of %s exists", shipmentRef)));
        return archive.fetch(tempItem.manifestKey()).orElseThrow(() -> new RuntimeException(String.format("Manifest of key %s for the shipment reference number %s encountered an error", tempItem.manifestKey(), shipmentRef)));
    }

    public void delete(String shipmentRef) {
        // Check if the shipment exists
        String key = shipments.get(shipmentRef).orElseThrow(() -> new ShipmentNotFoundException(String.format("No shipment reference number of %s exists", shipmentRef))).manifestKey();
        // Remove shipment
        shipments.remove(shipmentRef);

        // Manifest retained
    }
}
