package fr.iolabs.leaf.common.pagination;

import java.util.ArrayList;
import java.util.List;

public class PaginationResponse<T> {

	private List<T> items = new ArrayList<>();
	private Pagination pagination = new Pagination();

	public static <T> PaginationResponse<T> of(List<T> items, long total, int limit, int offset) {
		List<T> pageItems = items == null ? List.of() : List.copyOf(items);
		Pagination pagination = new Pagination();
		pagination.setTotal(total);
		pagination.setLimit(limit);
		pagination.setOffset(offset);
		pagination.setHasMore((long) offset + pageItems.size() < total);

		PaginationResponse<T> response = new PaginationResponse<>();
		response.items = pageItems;
		response.pagination = pagination;
		return response;
	}

	public List<T> getItems() {
		return items;
	}

	public void setItems(List<T> items) {
		this.items = items;
	}

	public Pagination getPagination() {
		return pagination;
	}

	public void setPagination(Pagination pagination) {
		this.pagination = pagination;
	}
}
