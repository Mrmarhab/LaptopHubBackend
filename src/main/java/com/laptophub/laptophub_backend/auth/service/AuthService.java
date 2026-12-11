package com.laptophub.laptophub_backend.auth.service;

import com.laptophub.laptophub_backend.auth.dto.request.RegisterRequest;
import com.laptophub.laptophub_backend.auth.dto.response.RegisterResponse;
import com.laptophub.laptophub_backend.auth.entity.UserAccount;
import com.laptophub.laptophub_backend.auth.repository.UserAccountRepository;
import com.laptophub.laptophub_backend.enums.ErrorCode;
import com.laptophub.laptophub_backend.exception.BadRequestException;
import com.laptophub.laptophub_backend.exception.ConflictException;
import com.laptophub.laptophub_backend.security.service.PasswordService;
import com.laptophub.laptophub_backend.util.PhoneNumberUtils;

import org.hibernate.exception.ConstraintViolationException;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Objects;

@Service
public class AuthService {

    private final UserAccountRepository userAccountRepository;

    private final PasswordService passwordService;

    public AuthService(
            UserAccountRepository userAccountRepository,
            PasswordService passwordService
    ) {

        this.userAccountRepository = userAccountRepository;
        this.passwordService = passwordService;
    }

    @Transactional
    public RegisterResponse register(
            RegisterRequest request
    ) {

        // 1. Normalize email

        String email = request.email()
                .strip()
                .toLowerCase(Locale.ROOT);

        // 2. Normalize phone number

        String phoneNumber = PhoneNumberUtils.normalize(
                request.phoneNumber()
        );

        // 3. Confirm password

        if (!Objects.equals(
                request.password(),
                request.confirmPassword()
        )) {

            throw new BadRequestException(
                    ErrorCode.PASSWORD_MISMATCH,
                    "Passwords do not match"
            );
        }

        // 4. Validate password policy

        passwordService.validatePassword(
                request.password()
        );

        // 5. Check duplicate email

        if (userAccountRepository.existsByEmail(email)) {

            throw duplicateEmailException();
        }

        // 6. Encode password using BCrypt

        String passwordHash =
                passwordService.encodePassword(
                        request.password()
                );

        // 7. Create customer account

        UserAccount account =
                UserAccount.createCustomer(
                        email,
                        passwordHash,
                        phoneNumber
                );

        // 8. Save customer account

        try {

            UserAccount savedAccount =
                    userAccountRepository.saveAndFlush(
                            account
                    );

            // 9. Return safe response DTO

            return RegisterResponse.from(savedAccount);

        } catch (DataIntegrityViolationException exception) {

            // Handle concurrent registrations using
            // the same email address.

            if (isDuplicateEmailViolation(exception)) {

                throw duplicateEmailException();
            }

            throw exception;
        }
    }

    private ConflictException duplicateEmailException() {

        return new ConflictException(
                ErrorCode.EMAIL_ALREADY_EXISTS,
                "An account with this email already exists"
        );
    }

    private boolean isDuplicateEmailViolation(
            Throwable exception
    ) {

        Throwable current = exception;

        while (current != null) {

            if (current instanceof
                    ConstraintViolationException violation) {

                if ("uq_user_accounts_email".equals(
                        violation.getConstraintName()
                )) {

                    return true;
                }
            }

            current = current.getCause();
        }

        return false;
    }
}