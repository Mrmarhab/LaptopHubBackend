package com.laptophub.laptophub_backend.auth.controller;

import com.laptophub.laptophub_backend.auth.dto.request.PhoneVerificationRequest;
import com.laptophub.laptophub_backend.auth.dto.response.PhoneVerificationStatusResponse;
import com.laptophub.laptophub_backend.auth.service.PhoneVerificationService;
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
@RequestMapping(ApiConstants.API_VERSION + "/auth/phone")
@Tag(
        name = "Phone Verification",
        description = "Account phone number verification APIs"
)
public class PhoneVerificationController {

    private final PhoneVerificationService
            phoneVerificationService;

    public PhoneVerificationController(
            PhoneVerificationService phoneVerificationService
    ) {

        this.phoneVerificationService =
                phoneVerificationService;
    }

    // ================================================
    // REQUEST OR RESEND OTP
    // ================================================

    @PostMapping("/request-otp")
    @Operation(
            summary = "Request phone verification OTP",
            description = "Requests or resends an OTP to the registered phone number"
    )
    public ResponseEntity<ApiResponse<Void>> requestOtp(
            @AuthenticationPrincipal Jwt jwt
    ) {

        UUID accountId =
                UUID.fromString(jwt.getSubject());

        phoneVerificationService.requestOtp(
                accountId
        );

        return ResponseEntity
                .ok()
                .cacheControl(CacheControl.noStore())
                .body(
                        ApiResponse.success(
                                "Phone verification OTP request processed successfully"
                        )
                );
    }

    // ================================================
    // VERIFY PHONE OTP
    // ================================================

    @PostMapping("/verify")
    @Operation(
            summary = "Verify phone number",
            description = "Verifies the registered phone number using a valid six-digit OTP"
    )
    public ResponseEntity<ApiResponse<Void>> verify(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody PhoneVerificationRequest request
    ) {

        UUID accountId =
                UUID.fromString(jwt.getSubject());

        phoneVerificationService.verify(
                accountId,
                request
        );

        return ResponseEntity
                .ok()
                .cacheControl(CacheControl.noStore())
                .body(
                        ApiResponse.success(
                                "Phone number verified successfully"
                        )
                );
    }

    // ================================================
    // GET PHONE VERIFICATION STATUS
    // ================================================

    @GetMapping("/status")
    @Operation(
            summary = "Get phone verification status",
            description = "Returns the authenticated account phone verification status"
    )
    public ResponseEntity<ApiResponse<PhoneVerificationStatusResponse>>
    getStatus(
            @AuthenticationPrincipal Jwt jwt
    ) {

        UUID accountId =
                UUID.fromString(jwt.getSubject());

        PhoneVerificationStatusResponse response =
                phoneVerificationService.getStatus(
                        accountId
                );

        return ResponseEntity
                .ok()
                .cacheControl(CacheControl.noStore())
                .body(
                        ApiResponse.success(
                                "Phone verification status retrieved successfully",
                                response
                        )
                );
    }
}