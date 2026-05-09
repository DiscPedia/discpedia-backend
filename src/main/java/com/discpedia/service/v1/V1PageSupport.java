package com.discpedia.service.v1;

import com.discpedia.dto.v1.PageResponse;
import java.util.function.Function;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

final class V1PageSupport {

	private V1PageSupport() {
	}

	static Pageable pageRequest(int page, int size, String sort) {
		int safePage = Math.max(page, 0);
		int safeSize = Math.min(Math.max(size, 1), 100);
		Sort resolvedSort = Sort.by(Sort.Direction.DESC, "id");
		if (sort != null && !sort.isBlank()) {
			String[] parts = sort.split(",", 2);
			Sort.Direction direction = parts.length == 2 && "asc".equalsIgnoreCase(parts[1])
					? Sort.Direction.ASC
					: Sort.Direction.DESC;
			resolvedSort = Sort.by(direction, parts[0]);
		}
		return PageRequest.of(safePage, safeSize, resolvedSort);
	}

	static <T, R> PageResponse<R> toResponse(Page<T> page, Function<T, R> mapper) {
		return new PageResponse<>(
				page.getContent().stream().map(mapper).toList(),
				page.getNumber(),
				page.getSize(),
				page.getTotalElements(),
				page.getTotalPages(),
				page.hasNext());
	}
}
