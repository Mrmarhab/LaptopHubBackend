package com.laptophub.laptophub_backend.address.validation;
import com.laptophub.laptophub_backend.exception.BadRequestException;

public final class AddressRules {
    private AddressRules() {}
    public static String normalizePhone(String raw) {
        if (raw == null) throw invalid();
        String value = raw.strip();
        if (value.matches("07[0-9]{8}")) value = "+94" + value.substring(1);
        if (!value.matches("\\+947[0-9]{8}")) throw invalid();
        return value;
    }
    private static BadRequestException invalid() {
        return new BadRequestException("INVALID_PHONE_NUMBER", "Invalid Sri Lankan mobile number");
    }
}
