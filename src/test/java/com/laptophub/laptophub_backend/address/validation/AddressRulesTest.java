package com.laptophub.laptophub_backend.address.validation;
import com.laptophub.laptophub_backend.exception.BadRequestException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class AddressRulesTest {
    @Test void localPhone() { assertEquals("+94771234567", AddressRules.normalizePhone("0771234567")); }
    @Test void internationalPhone() { assertEquals("+94771234567", AddressRules.normalizePhone("+94771234567")); }
    @Test void trimsPhone() { assertEquals("+94771234567", AddressRules.normalizePhone(" 0771234567 ")); }
    @Test void rejectsNull() { assertThrows(BadRequestException.class, () -> AddressRules.normalizePhone(null)); }
    @Test void rejectsLandline() { assertThrows(BadRequestException.class, () -> AddressRules.normalizePhone("0111234567")); }
    @Test void rejectsShortPhone() { assertThrows(BadRequestException.class, () -> AddressRules.normalizePhone("07712")); }
}
