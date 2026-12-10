package com.laptophub.laptophub_backend.pagination;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.Objects;

public record PageResponse<T>(

        List<T> content,

        int pageNumber,

        int pageSize,

        int numberOfElements,

        long totalElements,

        int totalPages,

        boolean first,

        boolean last,

        boolean hasNext,

        boolean hasPrevious,

        boolean empty

) {

    // Defensive copy of response content
    public PageResponse {
        content = List.copyOf(content);
    }

    // Convert Spring Data Page into our API response
    public static <T> PageResponse<T> from(Page<T> page) {

        Objects.requireNonNull(page, "Page must not be null");

        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getNumberOfElements(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast(),
                page.hasNext(),
                page.hasPrevious(),
                page.isEmpty()
        );
    }
}