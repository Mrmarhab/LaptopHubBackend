package com.laptophub.laptophub_backend.auth.controller;

import com.laptophub.laptophub_backend.auth.dto.request.ForgotPasswordRequest;
import com.laptophub.laptophub_backend.auth.dto.request.ResetPasswordRequest;
import com.laptophub.laptophub_backend.auth.service.PasswordResetService;
import com.laptophub.laptophub_backend.constant.ApiConstants;
import com.laptophub.laptophub_backend.dto.ApiResponse;

import jakarta.validation.Valid;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(
        ApiConstants.API_VERSION + "/auth/password"
)
public class PasswordResetController {

    private final PasswordResetService passwordResetService;

    public PasswordResetController(
            PasswordResetService passwordResetService
    ) {

        this.passwordResetService = passwordResetService;
    }

    @PostMapping("/forgot")
    public ResponseEntity<ApiResponse<Void>> forgot(
            @Valid @RequestBody ForgotPasswordRequest request
    ) {

        passwordResetService.forgotPassword(request);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.success(
                        "If the account is eligible, a password reset email will be sent"
                ));
    }

    @PostMapping("/reset")
    public ResponseEntity<ApiResponse<Void>> reset(
            @Valid @RequestBody ResetPasswordRequest request
    ) {

        passwordResetService.resetPassword(request);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.success(
                        "Password reset successfully"
                ));
    }
}