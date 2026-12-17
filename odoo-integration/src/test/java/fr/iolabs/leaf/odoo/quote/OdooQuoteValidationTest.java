package fr.iolabs.leaf.odoo.quote;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import fr.iolabs.leaf.common.errors.BadRequestException;
import fr.iolabs.leaf.common.errors.ValidationException;

class OdooQuoteValidationTest {

	private final OdooQuoteService service = new OdooQuoteService();

	@Test
	void missingBodyIsABadRequest() {
		assertThrows(BadRequestException.class, () -> service.createQuote(null, null));
	}

	@Test
	void invalidPartnerAndLinesAreReturnedTogether() {
		OdooCreateQuoteRequest request = new OdooCreateQuoteRequest();
		OdooCreateQuoteLineRequest line = new OdooCreateQuoteLineRequest();
		line.setProductId(0);
		line.setQuantity(0d);
		request.setLines(List.of(line));

		ValidationException exception = assertThrows(ValidationException.class, () -> service.createQuote(null, request));

		assertEquals("partnerId", exception.getErrors().get(0).getField());
		assertEquals("INVALID_VALUE", exception.getErrors().get(0).getCode());
		assertEquals("lines[0].productId", exception.getErrors().get(1).getField());
		assertEquals("lines[0].quantity", exception.getErrors().get(2).getField());
		assertEquals(3, exception.getErrors().size());
	}
}
