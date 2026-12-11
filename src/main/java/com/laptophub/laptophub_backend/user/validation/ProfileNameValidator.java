package com.laptophub.laptophub_backend.user.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class ProfileNameValidator implements ConstraintValidator<ValidProfileName, String> {
    @Override public boolean isValid(String value, ConstraintValidatorContext context) {
        return ProfileNameRules.isValid(value);
    }
}
