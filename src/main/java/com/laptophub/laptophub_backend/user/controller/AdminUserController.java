package com.laptophub.laptophub_backend.user.controller;

import com.laptophub.laptophub_backend.auth.enums.Role;
import com.laptophub.laptophub_backend.constant.ApiConstants;
import com.laptophub.laptophub_backend.dto.ApiResponse;
import com.laptophub.laptophub_backend.pagination.PageResponse;
import com.laptophub.laptophub_backend.user.dto.request.CreateDeliveryStaffRequest;
import com.laptophub.laptophub_backend.user.dto.response.AdminUserResponse;
import com.laptophub.laptophub_backend.user.service.AdminUserService;

import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping(ApiConstants.API_VERSION + "/admin/users")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Administrator users")
public class AdminUserController {

    private final AdminUserService service;

    public AdminUserController(
            AdminUserService service
    ) {
        this.service = service;
    }

    // ======================================================
    // GET ALL MANAGED USERS
    // ======================================================

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<AdminUserResponse>>> list(

            @RequestParam(required = false)
            String search,

            @RequestParam(required = false)
            Role role,

            @RequestParam(required = false)
            Boolean enabled,

            @RequestParam(required = false)
            Integer page,

            @RequestParam(required = false)
            Integer size,

            @RequestParam(required = false)
            String sortBy,

            @RequestParam(required = false)
            String sortDirection
    ) {

        PageResponse<AdminUserResponse> data =
                service.list(
                        search,
                        role,
                        enabled,
                        page,
                        size,
                        sortBy,
                        sortDirection
                );

        return ok("Users retrieved", data);
    }

    // ======================================================
    // GET INDIVIDUAL USER
    // ======================================================

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<AdminUserResponse>> get(
            @PathVariable UUID id
    ) {

        return ok(
                "User retrieved",
                service.get(id)
        );
    }

    // ======================================================
    // CREATE DELIVERY STAFF
    // ======================================================

    @PostMapping("/delivery-staff")
    public ResponseEntity<ApiResponse<AdminUserResponse>> create(
            @Valid @RequestBody
            CreateDeliveryStaffRequest request
    ) {

        AdminUserResponse data =
                service.createDeliveryStaff(request);

        URI location = URI.create(
                ApiConstants.API_VERSION
                        + "/admin/users/"
                        + data.id()
        );

        return ResponseEntity
                .created(location)
                .cacheControl(CacheControl.noStore())
                .body(
                        ApiResponse.success(
                                "Delivery staff created",
                                data
                        )
                );
    }

    // ======================================================
    // ENABLE USER ACCOUNT
    // ======================================================

    @PatchMapping("/{id}/enable")
    public ResponseEntity<ApiResponse<AdminUserResponse>> enable(
            @PathVariable UUID id
    ) {

        return ok(
                "Account enabled",
                service.enable(id)
        );
    }

    // ======================================================
    // DISABLE USER ACCOUNT
    // ======================================================

    @PatchMapping("/{id}/disable")
    public ResponseEntity<ApiResponse<AdminUserResponse>> disable(
            @PathVariable UUID id
    ) {

        return ok(
                "Account disabled",
                service.disable(id)
        );
    }

    // ======================================================
    // COMMON SUCCESS RESPONSE
    // ======================================================

    private static <T> ResponseEntity<ApiResponse<T>> ok(
            String message,
            T data
    ) {

        return ResponseEntity
                .ok()
                .cacheControl(CacheControl.noStore())
                .body(
                        ApiResponse.success(
                                message,
                                data
                        )
                );
    }
}