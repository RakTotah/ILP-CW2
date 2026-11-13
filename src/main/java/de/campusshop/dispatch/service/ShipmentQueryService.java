package de.campusshop.dispatch.service;

import de.campusshop.dispatch.dto.ShipmentSummary;
import de.campusshop.dispatch.mapper.ManifestMapper;
import de.campusshop.dispatch.repository.ManifestArchive;
import de.campusshop.dispatch.repository.ShipmentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Read and delete operations on registered shipments. Unknown shipments end in
 * {@code ShipmentNotFoundException} (404).
 *
 * <p>TODO (student): implement the four methods and document your deletion policy here — see
 * CW2 spec §2.1.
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
        // TODO: implement
        throw new UnsupportedOperationException("TODO: implement ShipmentQueryService.find");
    }

    /** Oldest dispatchDate first. */
    public List<ShipmentSummary> listByCarrier(String carrierId) {
        // TODO: implement
        throw new UnsupportedOperationException("TODO: implement ShipmentQueryService.listByCarrier");
    }

    /** The archived manifest bytes. */
    public byte[] manifest(String shipmentRef) {
        // TODO: implement
        throw new UnsupportedOperationException("TODO: implement ShipmentQueryService.manifest");
    }

    public void delete(String shipmentRef) {
        // TODO: implement
        throw new UnsupportedOperationException("TODO: implement ShipmentQueryService.delete");
    }
}
