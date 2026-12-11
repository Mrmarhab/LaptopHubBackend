package com.laptophub.laptophub_backend.auth.service;

import com.laptophub.laptophub_backend.auth.dto.request.LoginRequest;
import com.laptophub.laptophub_backend.auth.dto.response.LoginResponse;
import com.laptophub.laptophub_backend.auth.entity.UserAccount;
import com.laptophub.laptophub_backend.auth.repository.UserAccountRepository;
import com.laptophub.laptophub_backend.enums.ErrorCode;
import com.laptophub.laptophub_backend.exception.UnauthorizedException;
import com.laptophub.laptophub_backend.security.jwt.JwtService;
import com.laptophub.laptophub_backend.security.principal.CustomUserDetails;

import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class LoginService {

    private final AuthenticationManager authenticationManager;

    private final UserAccountRepository userAccountRepository;

    private final JwtService jwtService;

    private final RefreshTokenService refreshTokenService;

    public LoginService(
            AuthenticationManager authenticationManager,
            UserAccountRepository userAccountRepository,
            JwtService jwtService,
            RefreshTokenService refreshTokenService
    ) {

        this.authenticationManager = authenticationManager;

        this.userAccountRepository = userAccountRepository;

        this.jwtService = jwtService;

        this.refreshTokenService = refreshTokenService;
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {

        String email = request.email()
                .strip()
                .toLowerCase(Locale.ROOT);

        validatePasswordInput(request.password());

        Authentication authentication;

        try {

            authentication =
                    authenticationManager.authenticate(

                            UsernamePasswordAuthenticationToken
                                    .unauthenticated(
                                            email,
                                            request.password()
                                    )
                    );

        } catch (BadCredentialsException
                 | AccountStatusException
                 | UsernameNotFoundException exception) {

            throw invalidCredentials();
        }

        if (!authentication.isAuthenticated()
                || !(authentication.getPrincipal()
                instanceof CustomUserDetails principal)) {

            throw invalidCredentials();
        }

        UserAccount account = userAccountRepository
                .findByIdForUpdate(principal.getId())
                .orElseThrow(this::invalidCredentials);

        if (!account.isEnabled()
                || account.getCredentialVersion()
                != principal.getCredentialVersion()
                || account.getRole() != principal.getRole()) {

            throw invalidCredentials();
        }

        account.recordSuccessfulLogin();

        userAccountRepository.saveAndFlush(account);

        // Create refresh session

        RefreshTokenService.IssuedRefreshToken refreshToken =
                refreshTokenService.createSession(account);

        CustomUserDetails currentPrincipal =
                new CustomUserDetails(account);

        String accessToken;

        try {

            // Generate session-aware JWT

            accessToken = jwtService.generateAccessToken(
                    currentPrincipal,
                    refreshToken.sessionId()
            );

        } finally {

            currentPrincipal.eraseCredentials();
        }

        return new LoginResponse(

                accessToken,

                refreshToken.token(),

                "Bearer",

                jwtService.getAccessTokenExpirationSeconds(),

                refreshToken.expiresAt(),

                account.getId(),

                account.getEmail(),

                account.getRole(),

                account.isEmailVerified(),

                account.isPhoneVerified()
        );
    }

    private void validatePasswordInput(String password) {

        if (password == null || password.isBlank()) {

            throw invalidCredentials();
        }

        int passwordBytes = password
                .getBytes(StandardCharsets.UTF_8)
                .length;

        if (passwordBytes > 72) {

            throw invalidCredentials();
        }
    }

    private UnauthorizedException invalidCredentials() {

        return new UnauthorizedException(
                ErrorCode.INVALID_CREDENTIALS,
                "Invalid email or password"
        );
    }
}