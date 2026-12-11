package com.laptophub.laptophub_backend.auth.service;

import com.laptophub.laptophub_backend.auth.dto.request.RegisterRequest;
import com.laptophub.laptophub_backend.auth.dto.response.RegisterResponse;
import com.laptophub.laptophub_backend.auth.entity.UserAccount;
import com.laptophub.laptophub_backend.auth.enums.Role;
import com.laptophub.laptophub_backend.auth.repository.UserAccountRepository;
import com.laptophub.laptophub_backend.enums.ErrorCode;
import com.laptophub.laptophub_backend.exception.BadRequestException;
import com.laptophub.laptophub_backend.exception.ConflictException;
import com.laptophub.laptophub_backend.security.service.PasswordService;

import org.hibernate.exception.ConstraintViolationException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.dao.DataIntegrityViolationException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthServiceTest {

    private static final String EMAIL =
            "customer@example.com";

    private static final String PASSWORD =
            "MyLaptopPassword@2026";

    private static final String PASSWORD_HASH =
            "mock-bcrypt-hash";

    private UserAccountRepository repository;

    private PasswordService passwordService;

    private AuthService authService;

    @BeforeEach
    void setUp() {

        repository =
                mock(UserAccountRepository.class);

        passwordService =
                mock(PasswordService.class);

        authService = new AuthService(
                repository,
                passwordService
        );
    }

    // ================================================
    // TEST 01 - SUCCESSFUL REGISTRATION
    // ================================================

    @Test
    void shouldRegisterCustomer() {

        prepareSuccessfulRegistration();

        RegisterResponse response =
                authService.register(validRequest());

        assertNotNull(response);

        assertEquals(
                EMAIL,
                response.email()
        );

        assertEquals(
                "+94771234567",
                response.phoneNumber()
        );

        assertEquals(
                Role.CUSTOMER,
                response.role()
        );

        assertFalse(response.emailVerified());

        assertFalse(response.phoneVerified());

        verify(passwordService)
                .validatePassword(PASSWORD);

        verify(passwordService)
                .encodePassword(PASSWORD);

        verify(repository)
                .saveAndFlush(
                        argThat(account ->
                                EMAIL.equals(
                                        account.getEmail()
                                )
                                        && PASSWORD_HASH.equals(
                                        account.getPasswordHash()
                                )
                                        && Role.CUSTOMER.equals(
                                        account.getRole()
                                )
                                        && account.isEnabled()
                                        && !account.isEmailVerified()
                                        && !account.isPhoneVerified()
                                        && account.getCredentialVersion() == 0L
                        )
                );
    }

    // ================================================
    // TEST 02 - DUPLICATE EMAIL
    // ================================================

    @Test
    void shouldRejectDuplicateEmail() {

        when(repository.existsByEmail(EMAIL))
                .thenReturn(true);

        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> authService.register(validRequest())
        );

        assertEquals(
                ErrorCode.EMAIL_ALREADY_EXISTS.name(),
                exception.getCode()
        );

        verify(repository)
                .existsByEmail(EMAIL);

        verify(repository, never())
                .saveAndFlush(any(UserAccount.class));

        verify(passwordService, never())
                .encodePassword(anyString());
    }

    // ================================================
    // TEST 03 - PASSWORD MISMATCH
    // ================================================

    @Test
    void shouldRejectPasswordMismatch() {

        RegisterRequest request =
                new RegisterRequest(
                        EMAIL,
                        "0771234567",
                        PASSWORD,
                        "DifferentPassword@2026"
                );

        BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> authService.register(request)
        );

        assertEquals(
                ErrorCode.PASSWORD_MISMATCH.name(),
                exception.getCode()
        );

        verifyNoInteractions(
                repository,
                passwordService
        );
    }

    // ================================================
    // TEST 04 - EMAIL NORMALIZATION
    // ================================================

    @Test
    void shouldNormalizeEmail() {

        RegisterRequest request =
                new RegisterRequest(
                        "CUSTOMER@EXAMPLE.COM",
                        "0771234567",
                        PASSWORD,
                        PASSWORD
                );

        prepareSuccessfulRegistration();

        RegisterResponse response =
                authService.register(request);

        assertEquals(
                EMAIL,
                response.email()
        );

        verify(repository)
                .existsByEmail(EMAIL);
    }

    // ================================================
    // TEST 05 - LOCAL PHONE NORMALIZATION
    // ================================================

    @Test
    void shouldNormalizeLocalPhoneNumber() {

        prepareSuccessfulRegistration();

        RegisterResponse response =
                authService.register(validRequest());

        assertEquals(
                "+94771234567",
                response.phoneNumber()
        );

        verify(repository)
                .saveAndFlush(
                        argThat(account ->
                                "+94771234567".equals(
                                        account.getPhoneNumber()
                                )
                        )
                );
    }

    // ================================================
    // TEST 06 - INTERNATIONAL PHONE NUMBER
    // ================================================

    @Test
    void shouldAcceptInternationalPhoneNumber() {

        RegisterRequest request =
                new RegisterRequest(
                        EMAIL,
                        "+94771234567",
                        PASSWORD,
                        PASSWORD
                );

        prepareSuccessfulRegistration();

        RegisterResponse response =
                authService.register(request);

        assertEquals(
                "+94771234567",
                response.phoneNumber()
        );
    }

    // ================================================
    // TEST 07 - INVALID PHONE NUMBER
    // ================================================

    @Test
    void shouldRejectInvalidPhoneNumber() {

        RegisterRequest request =
                new RegisterRequest(
                        EMAIL,
                        "1234567",
                        PASSWORD,
                        PASSWORD
                );

        BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> authService.register(request)
        );

        assertEquals(
                ErrorCode.INVALID_PHONE_NUMBER.name(),
                exception.getCode()
        );

        verifyNoInteractions(
                repository,
                passwordService
        );
    }

    // ================================================
    // TEST 08 - INVALID PASSWORD
    // ================================================

    @Test
    void shouldRejectInvalidPassword() {

        String shortPassword = "Short123";

        RegisterRequest request =
                new RegisterRequest(
                        EMAIL,
                        "0771234567",
                        shortPassword,
                        shortPassword
                );

        doThrow(
                new BadRequestException(
                        ErrorCode.INVALID_PASSWORD_LENGTH,
                        "Password is too short"
                )
        ).when(passwordService)
                .validatePassword(shortPassword);

        BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> authService.register(request)
        );

        assertEquals(
                ErrorCode.INVALID_PASSWORD_LENGTH.name(),
                exception.getCode()
        );

        verifyNoInteractions(repository);

        verify(passwordService, never())
                .encodePassword(anyString());
    }

    // ================================================
    // TEST 09 - CONCURRENT DUPLICATE EMAIL
    // ================================================

    @Test
    void shouldHandleConcurrentDuplicateEmail() {

        prepareSuccessfulRegistration();

        ConstraintViolationException constraintException =
                mock(ConstraintViolationException.class);

        when(constraintException.getConstraintName())
                .thenReturn("uq_user_accounts_email");

        when(repository.saveAndFlush(
                any(UserAccount.class)
        )).thenThrow(
                new DataIntegrityViolationException(
                        "Duplicate email",
                        constraintException
                )
        );

        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> authService.register(validRequest())
        );

        assertEquals(
                ErrorCode.EMAIL_ALREADY_EXISTS.name(),
                exception.getCode()
        );

        verify(repository)
                .saveAndFlush(any(UserAccount.class));
    }

    // ================================================
    // TEST 10 - OTHER DATABASE ERRORS
    // ================================================

    @Test
    void shouldNotMisreportOtherDatabaseErrors() {

        prepareSuccessfulRegistration();

        when(repository.saveAndFlush(
                any(UserAccount.class)
        )).thenThrow(
                new DataIntegrityViolationException(
                        "Other database constraint violation"
                )
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> authService.register(validRequest())
        );
    }

    // ================================================
    // HELPER METHODS
    // ================================================

    private RegisterRequest validRequest() {

        return new RegisterRequest(
                EMAIL,
                "0771234567",
                PASSWORD,
                PASSWORD
        );
    }

    private void prepareSuccessfulRegistration() {

        when(repository.existsByEmail(EMAIL))
                .thenReturn(false);

        when(passwordService.encodePassword(PASSWORD))
                .thenReturn(PASSWORD_HASH);

        when(repository.saveAndFlush(
                any(UserAccount.class)
        )).thenAnswer(invocation ->
                invocation.getArgument(0)
        );
    }
}