package de.campusshop.dispatch.repository;

import de.campusshop.dispatch.config.DispatchProperties;
import de.campusshop.dispatch.exception.DuplicateManifestException;
import de.campusshop.dispatch.exception.ShipmentNotFoundException;
import de.campusshop.dispatch.mapper.ManifestMapper;
import de.campusshop.dispatch.model.ShipmentItem;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

import java.util.*;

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
    private final ManifestMapper mapper;
    private final String table;

    public DynamoShipmentRepository(DynamoDbClient dynamo, ManifestMapper mapper, DispatchProperties properties) {
        this.dynamo = dynamo;
		this.mapper = mapper;
		this.table = properties.shipments().table();
    }

    @Override
    public void put(ShipmentItem item) {

        Map<String, AttributeValue> itemMap = new HashMap<>();
        itemMap.put("shipmentRef", AttributeValue.fromS(item.shipmentRef()));
        itemMap.put("manifestNo", AttributeValue.builder().s(item.manifestNo()).build());
        itemMap.put("carrierId", AttributeValue.builder().s(item.carrierId()).build());
        itemMap.put("dispatchDate", AttributeValue.builder().s(item.dispatchDate().toString()).build());
        itemMap.put("registeredAt", AttributeValue.builder().s(item.registeredAt().toString()).build());
        itemMap.put("state", AttributeValue.builder().s(item.state().toString()).build());
        itemMap.put("parcelCount", AttributeValue.builder().n(String.valueOf(item.parcelCount())).build());
        itemMap.put("totalCharge", AttributeValue.builder().n(item.totalCharge().toPlainString()).build());
        itemMap.put("manifestKey", AttributeValue.builder().s(item.manifestKey()).build());

        try {
            dynamo.putItem(
                    PutItemRequest.builder()
                            .tableName(table)
                            .item(itemMap)
                            .conditionExpression("attribute_not_exists(shipmentRef)")
                            .build()
            );
        } catch (ConditionalCheckFailedException e) {
			throw new DuplicateManifestException(String.format("Manifest %s exists", item.manifestNo()));
		}
    }

    @Override
    public Optional<ShipmentItem> get(String shipmentRef) {
        // TODO: Unsure, probably wrong
        Map<String, AttributeValue> searchAttribute = Map.of(
                "shipmentRef",
                AttributeValue.builder().s(shipmentRef).build()
        );

        GetItemResponse item = null;
        try {
            item = dynamo.getItem(
                    GetItemRequest.builder()
                            .tableName(table)
                            .key(searchAttribute)
                            .consistentRead(true)
                            .build()
            );
        } catch (Exception e) {
			throw new RuntimeException(e);
		}

        return item.hasItem()?Optional.of(mapper.mapToItem(item.item())):Optional.empty();
    }

    @Override
    public boolean manifestExists(String manifestNo) {
        // TODO: Unsure
        return !dynamo.query(QueryRequest.builder().tableName(table)
				.keyConditionExpression("manifestNo = :manNo")
                        .indexName(MANIFEST_INDEX)
				.expressionAttributeValues(Map.of(":manNo", AttributeValue.fromS(manifestNo)))
				.build()).items().isEmpty();
    }

    @Override
    public List<ShipmentItem> listByCarrier(String carrierId) {
        // TODO: implement (Query on carrier-dispatch-index, oldest dispatchDate first)
        List<ShipmentItem> items = new ArrayList<>(dynamo.query(
				QueryRequest.builder()
                        .tableName(table)
						.keyConditionExpression("carrierId = :carID")
                        .expressionAttributeValues(Map.of(":carID", AttributeValue.fromS(carrierId)))
						.indexName(CARRIER_DISPATCH_INDEX)
						.build()
		).items().stream().map(mapper::mapToItem).toList());
        if (items.size() > 1) {
            items.sort((o1, o2) -> o1.dispatchDate().isBefore(o2.dispatchDate()) ? 1 : -1);
        }
        return items;
    }

    @Override
    public void remove(String shipmentRef) {
        // TODO: implement (DeleteItem)
        try {
            dynamo.deleteItem(
                    DeleteItemRequest.builder()
                            .key(Map.of("shipmentRef", AttributeValue.fromS(shipmentRef)))
                            .tableName(table)
                            .build()
            );
        } catch (ResourceNotFoundException e) {
			throw new ShipmentNotFoundException(shipmentRef);
		}
    }
}
