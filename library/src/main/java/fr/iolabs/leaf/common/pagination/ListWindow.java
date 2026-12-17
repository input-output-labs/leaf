package fr.iolabs.leaf.common.pagination;

import java.util.ArrayList;
import java.util.List;

import fr.iolabs.leaf.common.errors.BadRequestException;

/**
 * Fenêtre des listes historiques.
 * Un limit absent vaut {@link #DEFAULT_LIMIT}. Un offset absent vaut 0.
 * Une valeur hors bornes est refusée en 400.
 */
public final class ListWindow {

	public static final int DEFAULT_LIMIT = 50;

	private ListWindow() {
	}

	public static <T> List<T> apply(List<T> items, Integer limit, Integer offset) {
		int resolvedOffset = offset == null ? 0 : offset.intValue();
		if (resolvedOffset < 0) {
			throw new BadRequestException("offset must be >= 0");
		}
		int resolvedLimit = limit == null ? DEFAULT_LIMIT : limit.intValue();
		if (resolvedLimit <= 0) {
			throw new BadRequestException("limit must be > 0");
		}
		if (resolvedLimit > PaginationRequest.MAX_LIMIT) {
			throw new BadRequestException("limit must be <= " + PaginationRequest.MAX_LIMIT);
		}
		if (items == null || items.isEmpty() || resolvedOffset >= items.size()) {
			return List.of();
		}
		int end = Math.min(items.size(), resolvedOffset + resolvedLimit);
		return new ArrayList<>(items.subList(resolvedOffset, end));
	}
}
