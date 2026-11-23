package de.campusshop.dispatch.repository;

import de.campusshop.dispatch.config.DispatchProperties;
import de.campusshop.dispatch.exception.DuplicateManifestException;
import de.campusshop.dispatch.exception.ShipmentNotFoundException;
import de.campusshop.dispatch.model.ShipmentItem;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.fasterxml.jackson.databind.type.LogicalType.Map;

/**
 * DynamoDB implementation of {@link ShipmentRepository}. The table and both GSIs are pre-created by
 * the environment; never create them here. Use {@code GetItem} and {@code Query} only — no
 * {@code Scan}.
 *
 * <ul>
 *   <li>partition key {@code shipmentRef};</li>
 *   <li>{@code manifest-index}: partition key {@code manifestNo} (duplicate check);</li>
 *   <li>{@code carrier-dispatch-index}: partition key {@code carrierId}, sort key {@code dispatchDate}.</li>
 * </ul>
 *
 * <p>TODO (student): implement the five methods — see CW2 spec §4.2 and Appendix D.
 */
@Repository
@Profile("!inmemory")
public class DynamoShipmentRepository implements ShipmentRepository {

    static final String MANIFEST_INDEX = "manifest-index";
    static final String CARRIER_DISPATCH_INDEX = "carrier-dispatch-index";

    private final DynamoDbClient dynamo;
    private final String table;

    public DynamoShipmentRepository(DynamoDbClient dynamo, DispatchProperties properties) {
        this.dynamo = dynamo;
        this.table = properties.shipments().table();
    }

    @Override
    public void put(ShipmentItem item) {
        Map<String, AttributeValue> itemMap = new HashMap<>();
        itemMap.put("shipmentRef", AttributeValue.builder().s(item.shipmentRef()).build());
        itemMap.put("manifestNo", AttributeValue.builder().s(item.manifestNo()).build());
        itemMap.put("carrierId", AttributeValue.builder().s(item.carrierId()).build());
        itemMap.put("dispatchDate", AttributeValue.builder().s(item.dispatchDate().toString()).build());
        itemMap.put("registeredAt", AttributeValue.builder().s(item.registeredAt().toString()).build());
        itemMap.put("state", AttributeValue.builder().s(item.state().toString()).build());
        itemMap.put("parcelCount", AttributeValue.builder().n(String.valueOf(item.parcelCount())).build());
        itemMap.put("totalCharge", AttributeValue.builder().n(String.valueOf(item.totalCharge())).build());
        itemMap.put("manifestKey", AttributeValue.builder().s(item.manifestKey()).build());

        if (this.manifestExists(item.manifestNo())){
            throw new DuplicateManifestException(String.format("Manifest %s already exists", item.manifestNo()));
        }
        dynamo.putItem(PutItemRequest.builder().tableName(table).item(itemMap).build());
    }

    @Override
    public Optional<ShipmentItem> get(String shipmentRef) {
        // TODO: Unsure, probably wrong
        return dynamo.getItem(GetItemRequest.builder().attributesToGet(shipmentRef).build()).getValueForField("shipmentRef", ShipmentItem.class);
    }

    @Override
    public boolean manifestExists(String manifestNo) {
        // TODO: Unsure
        return dynamo.getItem(GetItemRequest.builder().attributesToGet(manifestNo).build()).getValueForField("manifestNo", ShipmentItem.class).isPresent();
    }

    @Override
    public List<ShipmentItem> listByCarrier(String carrierId) {
        // TODO: implement (Query on carrier-dispatch-index, oldest dispatchDate first)
//        List<ShipmentItem> items = dynamo.query(QueryRequest.builder().keyConditionExpression(String.format("carrierId = %s", carrierId)).build()).items();
        return List.of();
    }

    @Override
    public void remove(String shipmentRef) {
        // TODO: implement (DeleteItem)
        throw new UnsupportedOperationException("TODO: implement DynamoShipmentRepository.remove");
    }
}
