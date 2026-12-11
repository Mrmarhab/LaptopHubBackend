package com.laptophub.laptophub_backend.auth.service;

import com.laptophub.laptophub_backend.auth.dto.request.LoginRequest;
import com.laptophub.laptophub_backend.auth.dto.response.LoginResponse;
import com.laptophub.laptophub_backend.auth.entity.UserAccount;
import com.laptophub.laptophub_backend.auth.enums.Role;
import com.laptophub.laptophub_backend.auth.repository.UserAccountRepository;
import com.laptophub.laptophub_backend.enums.ErrorCode;
import com.laptophub.laptophub_backend.exception.UnauthorizedException;
import com.laptophub.laptophub_backend.security.jwt.JwtService;
import com.laptophub.laptophub_backend.security.principal.CustomUserDetails;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LoginServiceTest {

    private static final UUID ACCOUNT_ID =
            UUID.randomUUID();

    private static final UUID SESSION_ID =
            UUID.randomUUID();

    private static final String EMAIL =
            "customer@example.com";

    private static final String PASSWORD =
            "MyLaptopPassword@2026";

    private AuthenticationManager authenticationManager;
    private UserAccountRepository repository;
    private JwtService jwtService;
    private RefreshTokenService refreshTokenService;
    private LoginService loginService;

    private UserAccount account;
    private CustomUserDetails principal;

    @BeforeEach
    void setUp() {

        authenticationManager =
                mock(AuthenticationManager.class);

        repository =
                mock(UserAccountRepository.class);

        jwtService =
                mock(JwtService.class);

        refreshTokenService =
                mock(RefreshTokenService.class);

        loginService = new LoginService(
                authenticationManager,
                repository,
                jwtService,
                refreshTokenService
        );

        account = mock(UserAccount.class);

        when(account.getId())
                .thenReturn(ACCOUNT_ID);

        when(account.getEmail())
                .thenReturn(EMAIL);

        when(account.getPasswordHash())
                .thenReturn("mock-password-hash");

        when(account.getRole())
                .thenReturn(Role.CUSTOMER);

        when(account.isEnabled())
                .thenReturn(true);

        when(account.getCredentialVersion())
                .thenReturn(0L);

        principal = new CustomUserDetails(account);
    }

    @Test
    void shouldLoginSuccessfully() {

        prepareSuccessfulAuthentication();

        LoginResponse response =
                loginService.login(validRequest());

        assertEquals(
                "mock-access-token",
                response.accessToken()
        );

        assertEquals(
                "mock-refresh-token",
                response.refreshToken()
        );

        assertNotNull(
                response.refreshTokenExpiresAt()
        );

        assertEquals(
                "Bearer",
                response.tokenType()
        );

        assertEquals(900L, response.expiresIn());
        assertEquals(ACCOUNT_ID, response.userId());
        assertEquals(EMAIL, response.email());
        assertEquals(Role.CUSTOMER, response.role());

        assertFalse(response.emailVerified());
        assertFalse(response.phoneVerified());

        verify(repository)
                .findByIdForUpdate(ACCOUNT_ID);

        verify(account)
                .recordSuccessfulLogin();

        verify(repository)
                .saveAndFlush(account);

        verify(refreshTokenService)
                .createSession(account);

        verify(jwtService)
                .generateAccessToken(
                        any(CustomUserDetails.class),
                        eq(SESSION_ID)
                );
    }

    @Test
    void shouldNormalizeEmail() {

        prepareSuccessfulAuthentication();

        LoginRequest request = new LoginRequest(
                "CUSTOMER@EXAMPLE.COM",
                PASSWORD
        );

        loginService.login(request);

        verify(authenticationManager).authenticate(
                argThat(authentication ->
                        EMAIL.equals(
                                authentication.getName()
                        )
                )
        );
    }

    @Test
    void shouldRejectIncorrectPassword() {

        when(authenticationManager.authenticate(
                any(Authentication.class)
        )).thenThrow(
                new BadCredentialsException(
                        "Bad credentials"
                )
        );

        UnauthorizedException exception = assertThrows(
                UnauthorizedException.class,
                () -> loginService.login(validRequest())
        );

        assertEquals(
                ErrorCode.INVALID_CREDENTIALS.name(),
                exception.getCode()
        );

        verifyNoInteractions(
                repository,
                jwtService,
                refreshTokenService
        );
    }

    @Test
    void shouldRejectUnknownAccount() {

        when(authenticationManager.authenticate(
                any(Authentication.class)
        )).thenThrow(
                new UsernameNotFoundException(
                        "Account not found"
                )
        );

        UnauthorizedException exception = assertThrows(
                UnauthorizedException.class,
                () -> loginService.login(validRequest())
        );

        assertEquals(
                "Invalid email or password",
                exception.getMessage()
        );

        verifyNoInteractions(
                repository,
                jwtService,
                refreshTokenService
        );
    }

    @Test
    void shouldRejectDisabledAccountDuringAuthentication() {

        when(authenticationManager.authenticate(
                any(Authentication.class)
        )).thenThrow(
                new DisabledException("Account disabled")
        );

        assertThrows(
                UnauthorizedException.class,
                () -> loginService.login(validRequest())
        );

        verifyNoInteractions(
                repository,
                jwtService,
                refreshTokenService
        );
    }

    @Test
    void shouldRejectAccountDisabledAfterAuthentication() {

        prepareSuccessfulAuthentication();

        when(account.isEnabled())
                .thenReturn(false);

        assertThrows(
                UnauthorizedException.class,
                () -> loginService.login(validRequest())
        );

        verify(account, never())
                .recordSuccessfulLogin();

        verifyNoInteractions(
                jwtService,
                refreshTokenService
        );
    }

    @Test
    void shouldRejectDeletedAccount() {

        prepareSuccessfulAuthentication();

        when(repository.findByIdForUpdate(
                ACCOUNT_ID
        )).thenReturn(Optional.empty());

        assertThrows(
                UnauthorizedException.class,
                () -> loginService.login(validRequest())
        );

        verifyNoInteractions(
                jwtService,
                refreshTokenService
        );
    }

    @Test
    void shouldRejectChangedCredentialVersion() {

        prepareSuccessfulAuthentication();

        when(account.getCredentialVersion())
                .thenReturn(1L);

        assertThrows(
                UnauthorizedException.class,
                () -> loginService.login(validRequest())
        );

        verify(account, never())
                .recordSuccessfulLogin();

        verifyNoInteractions(
                jwtService,
                refreshTokenService
        );
    }

    @Test
    void shouldRejectChangedRole() {

        prepareSuccessfulAuthentication();

        when(account.getRole())
                .thenReturn(Role.ADMIN);

        assertThrows(
                UnauthorizedException.class,
                () -> loginService.login(validRequest())
        );

        verifyNoInteractions(
                jwtService,
                refreshTokenService
        );
    }

    @Test
    void shouldRejectPasswordOver72Bytes() {

        LoginRequest request = new LoginRequest(
                EMAIL,
                "a".repeat(73)
        );

        assertThrows(
                UnauthorizedException.class,
                () -> loginService.login(request)
        );

        verifyNoInteractions(
                authenticationManager,
                repository,
                jwtService,
                refreshTokenService
        );
    }

    @Test
    void shouldRejectOversizedUnicodePassword() {

        LoginRequest request = new LoginRequest(
                EMAIL,
                "😀".repeat(20)
        );

        assertThrows(
                UnauthorizedException.class,
                () -> loginService.login(request)
        );

        verifyNoInteractions(
                authenticationManager,
                repository,
                jwtService,
                refreshTokenService
        );
    }

    @Test
    void shouldPreserveVerificationStatus() {

        prepareSuccessfulAuthentication();

        when(account.isEmailVerified())
                .thenReturn(true);

        when(account.isPhoneVerified())
                .thenReturn(true);

        LoginResponse response =
                loginService.login(validRequest());

        assertTrue(response.emailVerified());
        assertTrue(response.phoneVerified());
    }

    @Test
    void shouldNotHideAuthenticationInfrastructureErrors() {

        when(authenticationManager.authenticate(
                any(Authentication.class)
        )).thenThrow(
                new InternalAuthenticationServiceException(
                        "Authentication infrastructure failure"
                )
        );

        assertThrows(
                InternalAuthenticationServiceException.class,
                () -> loginService.login(validRequest())
        );

        verifyNoInteractions(
                repository,
                jwtService,
                refreshTokenService
        );
    }

    private LoginRequest validRequest() {

        return new LoginRequest(
                EMAIL,
                PASSWORD
        );
    }

    private void prepareSuccessfulAuthentication() {

        Authentication authentication =
                UsernamePasswordAuthenticationToken
                        .authenticated(
                                principal,
                                null,
                                principal.getAuthorities()
                        );

        when(authenticationManager.authenticate(
                any(Authentication.class)
        )).thenReturn(authentication);

        when(repository.findByIdForUpdate(
                ACCOUNT_ID
        )).thenReturn(Optional.of(account));

        when(repository.saveAndFlush(account))
                .thenReturn(account);

        when(refreshTokenService.createSession(account))
                .thenReturn(
                        new RefreshTokenService.IssuedRefreshToken(
                                "mock-refresh-token",
                                Instant.now().plusSeconds(604800),
                                SESSION_ID
                        )
                );

        when(jwtService.generateAccessToken(
                any(CustomUserDetails.class),
                eq(SESSION_ID)
        )).thenReturn("mock-access-token");

        when(jwtService.getAccessTokenExpirationSeconds())
                .thenReturn(900L);
    }
}