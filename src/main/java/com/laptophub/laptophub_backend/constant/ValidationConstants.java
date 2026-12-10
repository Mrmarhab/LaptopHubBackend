package com.laptophub.laptophub_backend.constant;

public final class ValidationConstants {

    private ValidationConstants() {
    }

    // NAME VALIDATION
    public static final int NAME_MIN_LENGTH = 2;
    public static final int NAME_MAX_LENGTH = 100;

    // EMAIL VALIDATION
    public static final int EMAIL_MAX_LENGTH = 254;

    // PHONE NUMBER VALIDATION
    public static final String SRI_LANKAN_MOBILE_PATTERN =
            "^(?:\\+94|0)7[0-9]{8}$";

    public static final String INVALID_PHONE_NUMBER_MESSAGE =
            "Enter a valid Sri Lankan mobile number";

    // GENERAL TEXT VALIDATION
    public static final int SHORT_TEXT_MAX_LENGTH = 255;
    public static final int DESCRIPTION_MAX_LENGTH = 5000;

    // ADDRESS VALIDATION
    public static final int ADDRESS_LINE_MAX_LENGTH = 255;
    public static final int CITY_MAX_LENGTH = 100;

    // POSTAL CODE VALIDATION
    public static final String POSTAL_CODE_PATTERN =
            "^[0-9]{5}$";

    // SEARCH VALIDATION
    public static final int SEARCH_MAX_LENGTH = 100;
}