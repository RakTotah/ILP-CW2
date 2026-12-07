package de.campusshop.dispatch.repository;

import de.campusshop.dispatch.config.DispatchProperties;
import de.campusshop.dispatch.exception.DuplicateManifestException;
import de.campusshop.dispatch.exception.ShipmentNotFoundException;
import de.campusshop.dispatch.mapper.ManifestMapper;
import de.campusshop.dispatch.model.ShipmentItem;
import de.campusshop.dispatch.model.ShipmentState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static de.campusshop.dispatch.repository.DynamoShipmentRepository.CARRIER_DISPATCH_INDEX;
import static de.campusshop.dispatch.repository.DynamoShipmentRepository.MANIFEST_INDEX;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class DynamoTests {

	private DynamoShipmentRepository dynamoRepo;
	@Mock
	private DynamoDbClient dynamo = mock(DynamoDbClient.class);
	private final ManifestMapper mapper = new ManifestMapper();
	private final DispatchProperties properties = mock(DispatchProperties.class);

	@BeforeEach
	void setup(){
		when(properties.shipments()).thenReturn(new DispatchProperties.Shipments("hello"));
		dynamoRepo = new DynamoShipmentRepository(dynamo, mapper, properties);
	}

	@Test
	void dynamoReturnsItem(){

		Map<String, AttributeValue> searchAttribute = Map.of(
				"shipmentRef",
				AttributeValue.builder().s("1q24234").build()
		);

		ShipmentItem goalItem = new ShipmentItem(
				"joqijrgpoqejrgopieqjg",
				"eoqirnghpoenhrgoiejrog",
				"iehjrgopijewoprgijwepoijgpoweijorgew",
				LocalDate.now(),
				Instant.now(),
				ShipmentState.REGISTERED,
				123423424,
				BigDecimal.TEN,
				"jewr0gjewojrgopejg"
		);

		Map<String, AttributeValue> tempMap = mapper.itemToMap(goalItem);

		when(dynamo.getItem(
                GetItemRequest.builder()
                        .tableName("hello")
                        .key(searchAttribute)
                        .consistentRead(true)
                        .build()
        )).thenReturn(GetItemResponse.builder().item(tempMap).build());

		assertEquals(goalItem, dynamoRepo.get("1q24234").get());
	}

	@Test
	void emptyItemReturnsEmptyOptional(){

		Map<String, AttributeValue> searchAttribute = Map.of(
				"shipmentRef",
				AttributeValue.builder().s("1q24234").build()
		);

		when(dynamo.getItem(
				GetItemRequest.builder()
						.tableName("hello")
						.key(searchAttribute)
						.consistentRead(true)
						.build()
		)).thenReturn(GetItemResponse.builder().item(null).build());

		assertEquals(Optional.empty(), dynamoRepo.get("1q24234"));
	}

	@Test
	void failedReturnThrows(){

		Map<String, AttributeValue> searchAttribute = Map.of(
				"shipmentRef",
				AttributeValue.builder().s("1q24234").build()
		);

		when(dynamo.getItem(
				GetItemRequest.builder()
						.tableName("hello")
						.key(searchAttribute)
						.consistentRead(true)
						.build()
		)).thenThrow(RuntimeException.class);

		assertThrowsExactly(RuntimeException.class, () -> dynamoRepo.get("1q24234"));
	}

	@Test
	void queryThatFindsItemReturnsThatItExists(){
		ShipmentItem item1 = new ShipmentItem(
				"1",
				"123",
				"iehjrgopijewoprgijwepoijgpoweijorgew",
				LocalDate.parse("2026-10-11"),
				Instant.now(),
				ShipmentState.REGISTERED,
				123423424,
				BigDecimal.TEN,
				"jewr0gjewojrgopejg"
		);

		when(dynamo.query(QueryRequest.builder().tableName("hello")
				.keyConditionExpression("manifestNo = :manNo")
				.indexName(MANIFEST_INDEX)
				.expressionAttributeValues(Map.of(":manNo", AttributeValue.fromS("123")))
				.build())).thenReturn(QueryResponse.builder().items(List.of(mapper.itemToMap(item1))).build());
		assertEquals(true, dynamoRepo.manifestExists("123"));
	}

	@Test
	void queryThatDoesNotFindItemReturnsThatItDoesNotExist(){

		when(dynamo.query(QueryRequest.builder().tableName("hello")
				.keyConditionExpression("manifestNo = :manNo")
				.indexName(MANIFEST_INDEX)
				.expressionAttributeValues(Map.of(":manNo", AttributeValue.fromS("123")))
				.build())).thenReturn(QueryResponse.builder().items(List.of()).build());
		assertEquals(false, dynamoRepo.manifestExists("123"));
	}

	@Test
	void listByCarrierReturnsListOfOneItem(){
		ShipmentItem item1 = new ShipmentItem(
				"1",
				"1m",
				"iehjrgopijewoprgijwepoijgpoweijorgew",
				LocalDate.parse("2026-10-11"),
				Instant.now(),
				ShipmentState.REGISTERED,
				123423424,
				BigDecimal.TEN,
				"jewr0gjewojrgopejg"
		);

		when(dynamo.query(
				QueryRequest.builder()
						.tableName("hello")
						.keyConditionExpression("carrierId = :carID")
						.expressionAttributeValues(Map.of(":carID", AttributeValue.fromS("iehjrgopijewoprgijwepoijgpoweijorgew")))
						.indexName(CARRIER_DISPATCH_INDEX)
						.build()))
				.thenReturn(QueryResponse.builder().items(List.of(
						mapper.itemToMap(item1)
				)).build());

		assertEquals(
				List.of(1),
				dynamoRepo.listByCarrier("iehjrgopijewoprgijwepoijgpoweijorgew").stream().map(x -> Integer.parseInt(x.shipmentRef())).toList()
		);
	}

	@Test
	@Disabled
	void listByCarrierOrdersByDispatchDate(){

		ShipmentItem item1 = new ShipmentItem(
				"1",
				"1m",
				"iehjrgopijewoprgijwepoijgpoweijorgew",
				LocalDate.parse("2026-10-11"),
				Instant.now(),
				ShipmentState.REGISTERED,
				123423424,
				BigDecimal.TEN,
				"jewr0gjewojrgopejg"
		);

		ShipmentItem item2 = new ShipmentItem(
				"2",
				"2m",
				"iehjrgopijewoprgijwepoijgpoweijorgew",
				LocalDate.parse("2026-10-10"),
				Instant.now(),
				ShipmentState.REGISTERED,
				123423424,
				BigDecimal.TEN,
				"jewr0gjewojrgopejg"
		);

		ShipmentItem item3 = new ShipmentItem(
				"3",
				"3m",
				"iehjrgopijewoprgijwepoijgpoweijorgew",
				LocalDate.parse("2025-10-10"),
				Instant.now(),
				ShipmentState.REGISTERED,
				123423424,
				BigDecimal.TEN,
				"jewr0gjewojrgopejg"
		);

		when(dynamo.query(
				QueryRequest.builder()
						.tableName("hello")
						.keyConditionExpression("carrierId = :carID")
						.expressionAttributeValues(Map.of(":carID", AttributeValue.fromS("iehjrgopijewoprgijwepoijgpoweijorgew")))
						.indexName(CARRIER_DISPATCH_INDEX)
						.build()))
				.thenReturn(QueryResponse.builder().items(List.of(
						mapper.itemToMap(item1),
						mapper.itemToMap(item2),
						mapper.itemToMap(item3)
				)).build());
		assertEquals(
				List.of(3,2,1),
				dynamoRepo.listByCarrier("iehjrgopijewoprgijwepoijgpoweijorgew").stream().map(x -> Integer.parseInt(x.shipmentRef())).toList()
		);
	}

	@Test
	void puttingDuplicateThrows() {
		ShipmentItem item = new ShipmentItem(
				"3",
				"3m",
				"iehjrgopijewoprgijwepoijgpoweijorgew",
				LocalDate.parse("2025-10-10"),
				Instant.now(),
				ShipmentState.REGISTERED,
				123423424,
				BigDecimal.TEN,
				"jewr0gjewojrgopejg"
		);

		// Assume the item already exists in the repository
		when(dynamo.putItem(
						PutItemRequest.builder()
								.tableName("hello")
								.item(mapper.itemToMap(item))
								.conditionExpression("attribute_not_exists(shipmentRef)")
								.build()
				)
		).thenThrow(ConditionalCheckFailedException.class);

		assertThrowsExactly(DuplicateManifestException.class, () -> dynamoRepo.put(item));
	}

	@Test
	void deletingNonExistentItemThrows() {
		ShipmentItem item = new ShipmentItem(
				"3",
				"3m",
				"iehjrgopijewoprgijwepoijgpoweijorgew",
				LocalDate.parse("2025-10-10"),
				Instant.now(),
				ShipmentState.REGISTERED,
				123423424,
				BigDecimal.TEN,
				"jewr0gjewojrgopejg"
		);

		// Assume the item does not exist in the repository
		when(dynamo.deleteItem(
				DeleteItemRequest.builder()
						.key(Map.of("shipmentRef", AttributeValue.fromS(item.shipmentRef())))
						.tableName("hello")
						.build()
				)
		).thenThrow(ResourceNotFoundException.class);

		assertThrowsExactly(ShipmentNotFoundException.class, () -> dynamoRepo.remove(item.shipmentRef()));
	}
}
