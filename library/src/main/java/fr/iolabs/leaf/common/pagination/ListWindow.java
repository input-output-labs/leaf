package fr.iolabs.leaf.common.pagination;

import java.util.ArrayList;
import java.util.List;

import fr.iolabs.leaf.common.errors.BadRequestException;

/**
 * Fenêtre des listes.
 * Un limit absent vaut {@link PaginationRequest#DEFAULT_LIMIT}. Un offset absent vaut 0.
 * Une valeur hors bornes est refusée en 400.
 */
public final class ListWindow {

	private ListWindow() {
	}

	public static int resolveLimit(Integer limit) {
		int resolvedLimit = limit == null ? PaginationRequest.DEFAULT_LIMIT : limit.intValue();
		if (resolvedLimit <= 0) {
			throw new BadRequestException("limit must be > 0");
		}
		if (resolvedLimit > PaginationRequest.MAX_LIMIT) {
			throw new BadRequestException("limit must be <= " + PaginationRequest.MAX_LIMIT);
		}
		return resolvedLimit;
	}

	public static int resolveOffset(Integer offset) {
		int resolvedOffset = offset == null ? 0 : offset.intValue();
		if (resolvedOffset < 0) {
			throw new BadRequestException("offset must be >= 0");
		}
		return resolvedOffset;
	}

	public static <T> PaginationResponse<T> apply(List<T> items, Integer limit, Integer offset) {
		int resolvedLimit = resolveLimit(limit);
		int resolvedOffset = resolveOffset(offset);
		int total = items == null ? 0 : items.size();
		if (items == null || items.isEmpty() || resolvedOffset >= items.size()) {
			return PaginationResponse.of(List.of(), total, resolvedLimit, resolvedOffset);
		}
		int end = Math.min(items.size(), resolvedOffset + resolvedLimit);
		return PaginationResponse.of(new ArrayList<>(items.subList(resolvedOffset, end)), total, resolvedLimit, resolvedOffset);
	}
}
