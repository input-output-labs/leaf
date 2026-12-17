package fr.iolabs.leaf.common.pagination;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import fr.iolabs.leaf.common.errors.BadRequestException;

class PaginationTest {

	@Test
	void defaultsWhenParametersAreAbsent() {
		PaginationRequest request = PaginationRequest.of(null, null);

		assertEquals(PaginationRequest.DEFAULT_LIMIT, request.getLimit());
		assertEquals(0, request.getOffset());
	}

	@Test
	void rejectsInvalidLimitAndOffset() {
		assertThrows(BadRequestException.class, () -> PaginationRequest.of(0, 0));
		assertThrows(BadRequestException.class, () -> PaginationRequest.of(101, 0));
		assertThrows(BadRequestException.class, () -> PaginationRequest.of(20, -1));
	}

	@Test
	void hasMoreWhenAnotherPageRemains() {
		PaginationResponse<String> page = PaginationResponse.of(List.of("a", "b"), 5, 2, 0);

		assertEquals(2, page.getItems().size());
		assertEquals(5, page.getPagination().getTotal());
		assertEquals(2, page.getPagination().getLimit());
		assertEquals(0, page.getPagination().getOffset());
		assertTrue(page.getPagination().isHasMore());
	}

	@Test
	void hasMoreIsFalseOnTheLastPageAndOnAnEmptyCollection() {
		PaginationResponse<String> last = PaginationResponse.of(List.of("e"), 5, 2, 4);
		PaginationResponse<String> empty = PaginationResponse.of(null, 0, 20, 0);

		assertFalse(last.getPagination().isHasMore());
		assertTrue(empty.getItems().isEmpty());
		assertFalse(empty.getPagination().isHasMore());
		assertEquals(0, empty.getPagination().getTotal());
	}
}
