package fr.iolabs.leaf.common.pagination;

import fr.iolabs.leaf.common.errors.BadRequestException;

/**
 * Paramètres limit / offset du guide REST. Défaut 20, maximum 100.
 * Une valeur absente prend le défaut. Une valeur invalide lève BadRequestException.
 * Les listes historiques qui renvoient encore toute la collection ne doivent pas
 * appeler cette classe : l'absence de paramètre y signifie « tout ».
 */
public class PaginationRequest {

	public static final int DEFAULT_LIMIT = 20;
	public static final int MAX_LIMIT = 100;

	private final int limit;
	private final int offset;

	private PaginationRequest(int limit, int offset) {
		this.limit = limit;
		this.offset = offset;
	}

	public static PaginationRequest of(Integer limit, Integer offset) {
		int resolvedOffset = offset == null ? 0 : offset.intValue();
		if (resolvedOffset < 0) {
			throw new BadRequestException("offset must be >= 0");
		}
		int resolvedLimit = limit == null ? DEFAULT_LIMIT : limit.intValue();
		if (resolvedLimit <= 0) {
			throw new BadRequestException("limit must be > 0");
		}
		if (resolvedLimit > MAX_LIMIT) {
			throw new BadRequestException("limit must be <= " + MAX_LIMIT);
		}
		return new PaginationRequest(resolvedLimit, resolvedOffset);
	}

	public int getLimit() {
		return limit;
	}

	public int getOffset() {
		return offset;
	}
}
