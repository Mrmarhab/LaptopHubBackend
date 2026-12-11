package com.laptophub.laptophub_backend.user.controller;

import com.laptophub.laptophub_backend.constant.ApiConstants;
import com.laptophub.laptophub_backend.dto.ApiResponse;
import com.laptophub.laptophub_backend.user.dto.request.UpdateProfileRequest;
import com.laptophub.laptophub_backend.user.dto.response.CurrentUserResponse;
import com.laptophub.laptophub_backend.user.service.UserProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(ApiConstants.API_VERSION + "/users/me")
@PreAuthorize("hasAnyRole('CUSTOMER','ADMIN','DELIVERY_STAFF')")
@Tag(name = "User profile")
public class UserProfileController {
    private final UserProfileService service;
    public UserProfileController(UserProfileService service) { this.service = service; }

    @GetMapping
    @Operation(summary = "Get the authenticated account and its optional profile")
    public ResponseEntity<ApiResponse<CurrentUserResponse>> getMe() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(ApiResponse.success("User profile retrieved", service.getCurrentProfile()));
    }

    @PutMapping("/profile")
    @Operation(summary = "Create or update the authenticated account's profile")
    public ResponseEntity<ApiResponse<CurrentUserResponse>> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(ApiResponse.success("User profile saved", service.updateProfile(request)));
    }
}
