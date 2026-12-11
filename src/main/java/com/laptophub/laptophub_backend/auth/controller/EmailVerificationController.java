package com.laptophub.laptophub_backend.auth.controller;

import com.laptophub.laptophub_backend.auth.dto.request.EmailVerificationRequest;
import com.laptophub.laptophub_backend.auth.dto.response.EmailVerificationStatusResponse;
import com.laptophub.laptophub_backend.auth.service.EmailVerificationService;
import com.laptophub.laptophub_backend.constant.ApiConstants;
import com.laptophub.laptophub_backend.dto.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping(ApiConstants.API_VERSION + "/auth/email")
@Tag(
        name = "Email Verification",
        description = "Account email verification APIs"
)
public class EmailVerificationController {

    private final EmailVerificationService
            emailVerificationService;

    public EmailVerificationController(
            EmailVerificationService emailVerificationService
    ) {

        this.emailVerificationService =
                emailVerificationService;
    }

    // ================================================
    // REQUEST OR RESEND VERIFICATION EMAIL
    // ================================================

    @PostMapping("/request-verification")
    @Operation(
            summary = "Request verification email",
            description = "Requests or resends an email verification link"
    )
    public ResponseEntity<ApiResponse<Void>>
    requestVerification(
            @AuthenticationPrincipal Jwt jwt
    ) {

        UUID accountId =
                UUID.fromString(jwt.getSubject());

        emailVerificationService
                .requestVerification(accountId);

        return ResponseEntity
                .ok()
                .cacheControl(CacheControl.noStore())
                .body(
                        ApiResponse.success(
                                "Email verification request processed successfully"
                        )
                );
    }

    // ================================================
    // VERIFY EMAIL
    // ================================================

    @PostMapping("/verify")
    @Operation(
            summary = "Verify email address",
            description = "Verifies an email address using a valid single-use token"
    )
    public ResponseEntity<ApiResponse<Void>> verify(
            @Valid @RequestBody EmailVerificationRequest request
    ) {

        emailVerificationService.verify(request);

        return ResponseEntity
                .ok()
                .cacheControl(CacheControl.noStore())
                .body(
                        ApiResponse.success(
                                "Email verified successfully"
                        )
                );
    }

    // ================================================
    // GET EMAIL VERIFICATION STATUS
    // ================================================

    @GetMapping("/status")
    @Operation(
            summary = "Get email verification status",
            description = "Returns the authenticated account email verification status"
    )
    public ResponseEntity<ApiResponse<EmailVerificationStatusResponse>>
    getStatus(
            @AuthenticationPrincipal Jwt jwt
    ) {

        UUID accountId =
                UUID.fromString(jwt.getSubject());

        EmailVerificationStatusResponse response =
                emailVerificationService.getStatus(accountId);

        return ResponseEntity
                .ok()
                .cacheControl(CacheControl.noStore())
                .body(
                        ApiResponse.success(
                                "Email verification status retrieved successfully",
                                response
                        )
                );
    }
}