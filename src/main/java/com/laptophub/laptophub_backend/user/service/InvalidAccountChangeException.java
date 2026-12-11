package com.laptophub.laptophub_backend.user.service;

import com.laptophub.laptophub_backend.exception.BaseException;
import org.springframework.http.HttpStatus;
public class InvalidAccountChangeException extends BaseException { public InvalidAccountChangeException(){super("INVALID_ACCOUNT_CHANGE","Invalid or expired verification challenge",HttpStatus.BAD_REQUEST);} }
