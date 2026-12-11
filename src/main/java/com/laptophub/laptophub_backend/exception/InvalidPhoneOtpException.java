package com.laptophub.laptophub_backend.exception;

import com.laptophub.laptophub_backend.enums.ErrorCode;

import org.springframework.http.HttpStatus;

public class InvalidPhoneOtpException extends BaseException {

    public InvalidPhoneOtpException(String s) {

        super(
                ErrorCode.INVALID_PHONE_OTP,
                "Phone verification code is invalid or expired",
                HttpStatus.BAD_REQUEST
        );
    }
}