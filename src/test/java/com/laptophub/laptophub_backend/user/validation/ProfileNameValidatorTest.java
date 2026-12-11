package com.laptophub.laptophub_backend.user.validation;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ProfileNameValidatorTest {
    private final ProfileNameValidator validator = new ProfileNameValidator();
    @Test void acceptsOrdinaryName() { assertTrue(validator.isValid("  Alex  ", null)); }
    @Test void acceptsTamil() { assertTrue(validator.isValid("தமிழ்", null)); }
    @Test void acceptsSinhala() { assertTrue(validator.isValid("නිමල්", null)); }
    @Test void rejectsNull() { assertFalse(validator.isValid(null, null)); }
    @Test void rejectsBlank() { assertFalse(validator.isValid("   ", null)); }
    @Test void rejectsShort() { assertFalse(validator.isValid(" A ", null)); }
    @Test void rejectsLong() { assertFalse(validator.isValid("A".repeat(101), null)); }
    @Test void rejectsControl() { assertFalse(validator.isValid("Al\nex", null)); }
    @Test void acceptsBoundary() { assertTrue(validator.isValid("A".repeat(100), null)); }
    @Test void normalizes() { assertEquals("Alex", ProfileNameRules.normalize("  Alex  ")); }
}
