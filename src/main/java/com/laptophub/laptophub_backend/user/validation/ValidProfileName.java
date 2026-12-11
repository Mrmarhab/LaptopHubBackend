package com.laptophub.laptophub_backend.user.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = ProfileNameValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT, ElementType.METHOD, ElementType.ANNOTATION_TYPE, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidProfileName {
    String message() default "Name must contain 2 to 100 characters and no control characters";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
