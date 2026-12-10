package com.laptophub.laptophub_backend.validation.validator;

import com.laptophub.laptophub_backend.constant.ValidationConstants;
import com.laptophub.laptophub_backend.validation.annotation.ValidPhoneNumber;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

public class PhoneNumberValidator
        implements ConstraintValidator<ValidPhoneNumber, String> {

    private static final Pattern PHONE_PATTERN =
            Pattern.compile(
                    ValidationConstants.SRI_LANKAN_MOBILE_PATTERN
            );

    @Override
    public boolean isValid(
            String phoneNumber,
            ConstraintValidatorContext context
    ) {

        if (phoneNumber == null) {
            return true;
        }

        return PHONE_PATTERN
                .matcher(phoneNumber)
                .matches();
    }
}