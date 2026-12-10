package com.laptophub.laptophub_backend.pagination;

import com.laptophub.laptophub_backend.exception.BadRequestException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;

@Component
public class PaginationUtils {

    private final int defaultPageSize;
    private final int maxPageSize;

    public PaginationUtils(
            @Value("${spring.data.web.pageable.default-page-size:20}")
            int defaultPageSize,

            @Value("${spring.data.web.pageable.max-page-size:100}")
            int maxPageSize
    ) {

        if (defaultPageSize < 1
                || maxPageSize < defaultPageSize) {

            throw new IllegalArgumentException(
                    "Invalid pagination configuration"
            );
        }

        this.defaultPageSize = defaultPageSize;
        this.maxPageSize = maxPageSize;
    }

    // ================================================
    // CREATE VALIDATED PAGE REQUEST
    // ================================================

    public Pageable createPageable(
            Integer page,
            Integer size,
            String sortBy,
            String sortDirection,
            Set<String> allowedSortFields,
            String defaultSortField,
            String uniqueSortField
    ) {

        Objects.requireNonNull(
                allowedSortFields,
                "Allowed sort fields must not be null"
        );

        if (defaultSortField == null
                || uniqueSortField == null
                || !allowedSortFields.contains(defaultSortField)
                || !allowedSortFields.contains(uniqueSortField)) {

            throw new IllegalArgumentException(
                    "Invalid default sorting configuration"
            );
        }

        int pageNumber = validatePageNumber(page);
        int pageSize = validatePageSize(size);

        validateOffset(pageNumber, pageSize);

        String sortField = validateSortField(
                sortBy,
                allowedSortFields,
                defaultSortField
        );

        Sort.Direction direction =
                validateSortDirection(sortDirection);

        Sort sort = Sort.by(direction, sortField);

        // Stable ordering when primary sort values are equal
        if (!sortField.equals(uniqueSortField)) {

            sort = sort.and(
                    Sort.by(direction, uniqueSortField)
            );
        }

        return PageRequest.of(
                pageNumber,
                pageSize,
                sort
        );
    }

    // ================================================
    // VALIDATE PAGE NUMBER
    // ================================================

    private int validatePageNumber(Integer page) {

        if (page == null) {
            return 0;
        }

        if (page < 0) {

            throw new BadRequestException(
                    "INVALID_PAGE_NUMBER",
                    "Page number must be zero or greater"
            );
        }

        return page;
    }

    // ================================================
    // VALIDATE PAGE SIZE
    // ================================================

    private int validatePageSize(Integer size) {

        if (size == null) {
            return defaultPageSize;
        }

        if (size < 1 || size > maxPageSize) {

            throw new BadRequestException(
                    "INVALID_PAGE_SIZE",
                    "Page size must be between 1 and "
                            + maxPageSize
            );
        }

        return size;
    }

    // ================================================
    // VALIDATE OFFSET
    // ================================================

    private void validateOffset(int page, int size) {

        long offset = (long) page * size;

        if (offset > Integer.MAX_VALUE) {

            throw new BadRequestException(
                    "INVALID_PAGE_OFFSET",
                    "Requested page offset is too large"
            );
        }
    }

    // ================================================
    // VALIDATE SORT FIELD
    // ================================================

    private String validateSortField(
            String sortBy,
            Set<String> allowedSortFields,
            String defaultSortField
    ) {

        String field = sortBy == null
                ? defaultSortField
                : sortBy.trim();

        if (!allowedSortFields.contains(field)) {

            throw new BadRequestException(
                    "INVALID_SORT_FIELD",
                    "Requested sorting field is not supported"
            );
        }

        return field;
    }

    // ================================================
    // VALIDATE SORT DIRECTION
    // ================================================

    private Sort.Direction validateSortDirection(
            String sortDirection
    ) {

        if (sortDirection == null) {
            return Sort.Direction.DESC;
        }

        String direction = sortDirection
                .trim()
                .toUpperCase(Locale.ROOT);

        return switch (direction) {

            case "ASC" -> Sort.Direction.ASC;

            case "DESC" -> Sort.Direction.DESC;

            default -> throw new BadRequestException(
                    "INVALID_SORT_DIRECTION",
                    "Sort direction must be ASC or DESC"
            );
        };
    }
}