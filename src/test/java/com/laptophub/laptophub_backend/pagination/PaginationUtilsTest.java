package com.laptophub.laptophub_backend.pagination;

import com.laptophub.laptophub_backend.exception.BadRequestException;
import org.junit.jupiter.api.Test;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
class PaginationUtilsTest {
    private final PaginationUtils utils = new PaginationUtils(20, 100);
    private final Set<String> fields = Set.of("id", "price", "createdAt");
    @Test void defaults() {
        var p = utils.createPageable(null, null, null, null, fields, "createdAt", "id");
        assertEquals(0, p.getPageNumber()); assertEquals(20, p.getPageSize());
        assertTrue(p.getSort().getOrderFor("createdAt").isDescending());
        assertNotNull(p.getSort().getOrderFor("id"));
    }
    @Test void rejectsInvalidSize() {
        assertEquals("INVALID_PAGE_SIZE", assertThrows(BadRequestException.class,
                () -> utils.createPageable(0, 101, null, null, fields, "createdAt", "id")).getCode());
    }
    @Test void rejectsUnknownSort() {
        assertThrows(BadRequestException.class, () -> utils.createPageable(0, 20, "passwordHash", "ASC", fields, "createdAt", "id"));
    }
    @Test void rejectsOffsetOverflow() {
        assertThrows(BadRequestException.class, () -> utils.createPageable(Integer.MAX_VALUE, 100, null, null, fields, "createdAt", "id"));
    }
}
