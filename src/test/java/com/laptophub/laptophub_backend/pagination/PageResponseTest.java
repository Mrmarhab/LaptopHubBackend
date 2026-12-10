package com.laptophub.laptophub_backend.pagination;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class PageResponseTest {
    @Test void preservesMetadata() {
        var response = PageResponse.from(new PageImpl<>(List.of("A", "B"), PageRequest.of(0, 2), 5));
        assertEquals(5, response.totalElements()); assertEquals(3, response.totalPages());
        assertTrue(response.hasNext()); assertFalse(response.last());
        assertThrows(UnsupportedOperationException.class, () -> response.content().clear());
    }
}
