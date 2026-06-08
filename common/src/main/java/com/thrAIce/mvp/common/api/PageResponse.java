package com.thrAIce.mvp.common.api;

import java.util.List;

/**
 * Stable, product-owned pagination DTO.
 *
 * We intentionally do NOT expose Spring Data's {@code PageImpl} JSON structure.
 */
public record PageResponse<T>(
		List<T> content,
		long totalElements,
		int totalPages,
		int size,
		int number
) {
}

