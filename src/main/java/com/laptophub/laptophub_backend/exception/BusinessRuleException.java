package com.laptophub.laptophub_backend.exception;

import com.laptophub.laptophub_backend.enums.ErrorCode;
import org.springframework.http.HttpStatus;

public class BusinessRuleException extends BaseException {

    public BusinessRuleException(String message) {
        this(ErrorCode.BUSINESS_RULE_VIOLATION, message);
    }

    public BusinessRuleException(
            ErrorCode code,
            String message
    ) {
        super(code, message, HttpStatus.valueOf(422));
    }

    public BusinessRuleException(
            String code,
            String message
    ) {
        super(code, message, HttpStatus.valueOf(422));
    }
}