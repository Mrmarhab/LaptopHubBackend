package com.laptophub.laptophub_backend.util;

import com.laptophub.laptophub_backend.constant.ValidationConstants;
import com.laptophub.laptophub_backend.enums.ErrorCode;
import com.laptophub.laptophub_backend.exception.BadRequestException;

import java.util.regex.Pattern;

public final class PhoneNumberUtils {

    private static final Pattern PHONE_PATTERN =
            Pattern.compile(
                    ValidationConstants.SRI_LANKAN_MOBILE_PATTERN
            );

    private PhoneNumberUtils() {
    }

    public static String normalize(String phoneNumber) {

        if (phoneNumber == null
                || !PHONE_PATTERN.matcher(phoneNumber).matches()) {

            throw new BadRequestException(
                    ErrorCode.INVALID_PHONE_NUMBER,
                    "Enter a valid Sri Lankan mobile number"
            );
        }

        if (phoneNumber.startsWith("0")) {

            return "+94" + phoneNumber.substring(1);
        }

        return phoneNumber;
    }
}