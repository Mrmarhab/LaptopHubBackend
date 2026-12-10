package com.laptophub.laptophub_backend.validation.validator;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class PhoneNumberValidatorTest {

    private final PhoneNumberValidator validator =
            new PhoneNumberValidator();

    @ParameterizedTest
    @ValueSource(strings = {
            "0771234567",
            "0712345678",
            "+94771234567"
    })
    void shouldAcceptValidPhoneNumbers(String phoneNumber) {

        assertTrue(validator.isValid(phoneNumber, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            " ",
            "077123456",
            "07712345678",
            "771234567",
            "0112345678",
            "077ABC4567",
            "077 123 4567",
            "+44771234567"
    })
    void shouldRejectInvalidPhoneNumbers(String phoneNumber) {

        assertFalse(validator.isValid(phoneNumber, null));
    }

    @Test
    void shouldAllowNullForOptionalFields() {

        assertTrue(validator.isValid(null, null));
    }
}