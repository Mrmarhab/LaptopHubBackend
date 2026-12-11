package com.laptophub.laptophub_backend.user.validation;

import com.laptophub.laptophub_backend.constant.ValidationConstants;
import com.laptophub.laptophub_backend.exception.BadRequestException;

public final class ProfileNameRules {
    private ProfileNameRules() {}
    public static boolean isValid(String value) {
        if (value == null) return false;
        String name = value.strip();
        int length = name.codePointCount(0, name.length());
        return length >= ValidationConstants.NAME_MIN_LENGTH
                && length <= ValidationConstants.NAME_MAX_LENGTH
                && name.codePoints().noneMatch(c -> Character.isISOControl(c))
                && name.codePoints().anyMatch(c -> !Character.isWhitespace(c) && !Character.isSpaceChar(c));
    }
    public static String normalize(String value) {
        if (!isValid(value)) throw new BadRequestException("INVALID_PROFILE_NAME", "Name must contain 2 to 100 characters and no control characters");
        return value.strip();
    }
}
