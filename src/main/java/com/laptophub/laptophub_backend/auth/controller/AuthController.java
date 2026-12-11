package com.laptophub.laptophub_backend.auth.controller;

import com.laptophub.laptophub_backend.auth.dto.request.LoginRequest;
import com.laptophub.laptophub_backend.auth.dto.request.RegisterRequest;
import com.laptophub.laptophub_backend.auth.dto.request.RefreshTokenRequest;

import com.laptophub.laptophub_backend.auth.dto.response.LoginResponse;
import com.laptophub.laptophub_backend.auth.dto.response.RegisterResponse;
import com.laptophub.laptophub_backend.auth.dto.response.RefreshTokenResponse;

import com.laptophub.laptophub_backend.auth.service.AuthService;
import com.laptophub.laptophub_backend.auth.service.LoginService;
import com.laptophub.laptophub_backend.auth.service.RefreshRotationService;
import com.laptophub.laptophub_backend.auth.service.LogoutService;

import com.laptophub.laptophub_backend.constant.ApiConstants;
import com.laptophub.laptophub_backend.dto.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping(ApiConstants.API_VERSION + "/auth")
@Tag(
        name = "Authentication",
        description = "Account authentication APIs"
)
public class AuthController {

    private final AuthService authService;

    private final LoginService loginService;

    private final RefreshRotationService refreshRotationService;

    private final LogoutService logoutService;

    public AuthController(
            AuthService authService,
            LoginService loginService,
            RefreshRotationService refreshRotationService,
            LogoutService logoutService
    ) {

        this.authService = authService;

        this.loginService = loginService;

        this.refreshRotationService = refreshRotationService;

        this.logoutService = logoutService;
    }

    // ================================================
    // CUSTOMER REGISTRATION
    // ================================================

    @PostMapping("/register")
    @Operation(summary = "Register a customer")
    public ResponseEntity<ApiResponse<RegisterResponse>>
    register(
            @Valid @RequestBody RegisterRequest request
    ) {

        RegisterResponse response =
                authService.register(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        ApiResponse.success(
                                "Customer registered successfully",
                                response
                        )
                );
    }

    // ================================================
    // ACCOUNT LOGIN
    // ================================================

    @PostMapping("/login")
    @Operation(summary = "Login")
    public ResponseEntity<ApiResponse<LoginResponse>>
    login(
            @Valid @RequestBody LoginRequest request
    ) {

        LoginResponse response =
                loginService.login(request);

        return ResponseEntity
                .ok()
                .cacheControl(CacheControl.noStore())
                .header("Pragma", "no-cache")
                .body(
                        ApiResponse.success(
                                "Login successful",
                                response
                        )
                );
    }

    // ================================================
    // REFRESH TOKEN ROTATION
    // ================================================

    @PostMapping("/refresh")
    @Operation(summary = "Refresh access token")
    public ResponseEntity<ApiResponse<RefreshTokenResponse>>
    refresh(
            @Valid @RequestBody RefreshTokenRequest request
    ) {

        RefreshTokenResponse response =
                refreshRotationService.refresh(request);

        return ResponseEntity
                .ok()
                .cacheControl(CacheControl.noStore())
                .header("Pragma", "no-cache")
                .body(
                        ApiResponse.success(
                                "Token refreshed successfully",
                                response
                        )
                );
    }

    // ================================================
    // LOGOUT FROM CURRENT DEVICE
    // ================================================

    @PostMapping("/logout")
    @Operation(summary = "Logout from current device")
    public ResponseEntity<ApiResponse<Void>> logout(
            @AuthenticationPrincipal Jwt jwt
    ) {

        UUID accountId =
                UUID.fromString(jwt.getSubject());

        UUID sessionId =
                UUID.fromString(
                        jwt.getClaimAsString("sid")
                );

        logoutService.logout(
                accountId,
                sessionId
        );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Logout successful"
                )
        );
    }

    // ================================================
    // LOGOUT FROM ALL DEVICES
    // ================================================

    @PostMapping("/logout-all")
    @Operation(summary = "Logout from all devices")
    public ResponseEntity<ApiResponse<Void>> logoutAll(
            @AuthenticationPrincipal Jwt jwt
    ) {

        UUID accountId =
                UUID.fromString(jwt.getSubject());

        UUID sessionId =
                UUID.fromString(
                        jwt.getClaimAsString("sid")
                );

        long credentialVersion =
                ((Number) jwt.getClaims().get(
                        "credential_version"
                )).longValue();

        logoutService.logoutAll(
                accountId,
                sessionId,
                credentialVersion
        );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Logged out from all devices successfully"
                )
        );
    }
}