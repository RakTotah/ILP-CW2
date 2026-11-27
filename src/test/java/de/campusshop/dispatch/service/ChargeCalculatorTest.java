package de.campusshop.dispatch.service;


import de.campusshop.dispatch.model.Tariff;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.math.RoundingMode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ChargeCalculatorTest {

	private final ChargeCalculator calculator = new ChargeCalculator();

	@Test
	void basicChargeCalculatorTest(){
		Tariff tariff = new Tariff(
				"123",
				"superService",
				BigDecimal.TEN,
				BigDecimal.TWO,
				BigDecimal.TEN
		);

		BigDecimal weightKg = BigDecimal.TWO;

		assertEquals(BigDecimal.valueOf(154).setScale(2, RoundingMode.HALF_UP), calculator.charge(tariff, weightKg));
	}

	@Test
	void roundUpTest(){
		// Should be 154.055 -> 154.06
		Tariff tariff = new Tariff(
				"123",
				"superService",
				BigDecimal.valueOf(10.005),
				BigDecimal.TWO,
				BigDecimal.TEN
		);

		BigDecimal weightKg = BigDecimal.TWO;

		assertEquals(BigDecimal.valueOf(154.06).setScale(2, RoundingMode.HALF_UP), calculator.charge(tariff, weightKg));
	}

	@Test
	void roundDownTest(){
		// Should be 154.044 -> 154.04
		Tariff tariff = new Tariff(
				"123",
				"superService",
				BigDecimal.valueOf(10.004),
				BigDecimal.TWO,
				BigDecimal.TEN
		);

		BigDecimal weightKg = BigDecimal.TWO;

		assertEquals(BigDecimal.valueOf(154.04).setScale(2, RoundingMode.HALF_UP), calculator.charge(tariff, weightKg));
	}

}
