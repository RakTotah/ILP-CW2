package de.campusshop.dispatch.mapper;

import de.campusshop.dispatch.client.TariffClient;
import de.campusshop.dispatch.dto.ParcelCharge;
import de.campusshop.dispatch.dto.ShipmentRecord;
import de.campusshop.dispatch.dto.ShipmentSummary;
import de.campusshop.dispatch.dto.TariffResponse;
import de.campusshop.dispatch.model.RatedParcel;
import de.campusshop.dispatch.model.ShipmentItem;
import de.campusshop.dispatch.model.ShipmentState;
import de.campusshop.dispatch.model.Tariff;
import de.campusshop.dispatch.service.ChargeCalculator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ManifestMapperTest {

	@Mock
	private TariffClient tariffClient;

	private final ChargeCalculator calculator = new ChargeCalculator();
	private final ManifestMapper mapper = new ManifestMapper();

	@Test
	void toTariffCorrectlyMapsResponse(){
		TariffResponse response = new TariffResponse(
				"123",
				"superService",
				BigDecimal.TEN,
				BigDecimal.TWO,
				BigDecimal.ONE,
				12
		);

		assertEquals(
				new Tariff(
					response.tariffCode(),
						response.serviceName(),
						response.baseFee(),
						response.pricePerKg(),
						response.fuelSurchargeRate()
		    	),
				mapper.toTariff(response)
		);
	}

	@Test
	void toParcelChargeCorrectlyMapsRatedParcel(){
		when(tariffClient.findTariff("123t")).thenReturn(
				Optional.of(
						new Tariff(
								"123",
								"superService",
								BigDecimal.TEN,
								BigDecimal.TWO,
								BigDecimal.ONE
						)
				)
		);

		RatedParcel rParcel = new RatedParcel(
				1,
				"123t",
				BigDecimal.TWO,
				tariffClient.findTariff("123t").get(),
				calculator.charge(tariffClient.findTariff("123t").get(), BigDecimal.TWO)
		);

		assertEquals(
				new ParcelCharge(
						rParcel.parcelNo(),
						rParcel.tariffCode(),
						rParcel.tariff().serviceName(),
						rParcel.weightKg(),
						rParcel.tariff().baseFee(),
						rParcel.tariff().pricePerKg(),
						rParcel.tariff().fuelSurchargeRate(),
						rParcel.charge(),
						rParcel.rating()
				),
				mapper.toParcelCharge(rParcel)
		);
	}

	@Test
	void toParcelChargeCorrectlyMapsUnratedParcel() {
		when(tariffClient.findTariff("123t")).thenReturn(Optional.empty());

		RatedParcel rParcel = new RatedParcel(
				1,
				"123t",
				BigDecimal.TWO,
				tariffClient.findTariff("123t").orElse(null),
				tariffClient.findTariff("123t").isPresent() ? calculator.charge(tariffClient.findTariff("123t").get(), BigDecimal.TWO) : null
		);

		assertEquals(
				new ParcelCharge(
						rParcel.parcelNo(),
						rParcel.tariffCode(),
						null,
						rParcel.weightKg(),
						null,
						null,
						null,
						null,
						rParcel.rating()
				),
				mapper.toParcelCharge(rParcel)
		);
	}

	@Test
	void toRecordCorrectlyMapsShipmentItemAndParcels() {
		RatedParcel p1 = new RatedParcel(
				1,
				"123",
				BigDecimal.ONE,
				new Tariff(
						"123",
						"superService",
						BigDecimal.TEN,
						BigDecimal.TWO,
						BigDecimal.ONE
				),
				calculator.charge(new Tariff(
						"123",
						"superService",
						BigDecimal.TEN,
						BigDecimal.TWO,
						BigDecimal.ONE
				), BigDecimal.ONE)
		);

		RatedParcel p2 = new RatedParcel(
				2,
				"123",
				BigDecimal.TWO,
				new Tariff(
						"123",
						"superService",
						BigDecimal.TEN,
						BigDecimal.TWO,
						BigDecimal.ONE
				),
				calculator.charge(new Tariff(
						"123",
						"superService",
						BigDecimal.TEN,
						BigDecimal.TWO,
						BigDecimal.ONE
				), BigDecimal.TWO)
		);

		ShipmentItem item = new ShipmentItem(
				"1234",
				"12345",
				"1234534",
				LocalDate.now(),
				Instant.now(),
				ShipmentState.REGISTERED,
				2,
				p1.charge().add(p2.charge()),
				"19358219385"
		);

		assertEquals(
				new ShipmentRecord(
						"1234",
						"12345",
						"1234534",
						item.dispatchDate(),
						item.registeredAt(),
						ShipmentState.REGISTERED,
						2,
						item.totalCharge(),
						"19358219385",
						List.of(mapper.toParcelCharge(p1), mapper.toParcelCharge(p2))
				),
				mapper.toRecord(item, List.of(p1, p2)
		));
	}

	@Test
	void toSummaryCorrectlyMapsShipmentItem(){
		RatedParcel p1 = new RatedParcel(
				1,
				"123",
				BigDecimal.ONE,
				new Tariff(
						"123",
						"superService",
						BigDecimal.TEN,
						BigDecimal.TWO,
						BigDecimal.ONE
				),
				calculator.charge(new Tariff(
						"123",
						"superService",
						BigDecimal.TEN,
						BigDecimal.TWO,
						BigDecimal.ONE
				), BigDecimal.ONE)
		);

		RatedParcel p2 = new RatedParcel(
				2,
				"123",
				BigDecimal.TWO,
				new Tariff(
						"123",
						"superService",
						BigDecimal.TEN,
						BigDecimal.TWO,
						BigDecimal.ONE
				),
				calculator.charge(new Tariff(
						"123",
						"superService",
						BigDecimal.TEN,
						BigDecimal.TWO,
						BigDecimal.ONE
				), BigDecimal.TWO)
		);

		ShipmentItem item = new ShipmentItem(
				"1234",
				"12345",
				"1234534",
				LocalDate.now(),
				Instant.now(),
				ShipmentState.REGISTERED,
				2,
				p1.charge().add(p2.charge()),
				"19358219385"
		);

		assertEquals(
				new ShipmentSummary(
						"1234",
						"12345",
						"1234534",
						item.dispatchDate(),
						item.registeredAt(),
						ShipmentState.REGISTERED,
						2,
						item.totalCharge(),
						"19358219385"
				),
				mapper.toSummary(item)
		);
	}

	@Test
	void mapToItemCorrectlyReturnsShipmentItem(){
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

		Map<String, AttributeValue> tempMap = Map.of(
				"shipmentRef", AttributeValue.fromS(goalItem.shipmentRef()),
				"manifestNo", AttributeValue.fromS(goalItem.manifestNo()),
				"carrierId", AttributeValue.fromS(goalItem.carrierId()),
				"dispatchDate", AttributeValue.fromS(goalItem.dispatchDate().toString()),
				"registeredAt", AttributeValue.fromS(goalItem.registeredAt().toString()),
				"state", AttributeValue.fromS(goalItem.state().toString()),
				"parcelCount", AttributeValue.fromN(String.valueOf(goalItem.parcelCount())),
				"totalCharge", AttributeValue.fromN(String.valueOf(goalItem.totalCharge())),
				"manifestKey", AttributeValue.fromS(String.valueOf(goalItem.manifestKey()))
		);

		assertEquals(goalItem, mapper.mapToItem(tempMap));
	}
}
