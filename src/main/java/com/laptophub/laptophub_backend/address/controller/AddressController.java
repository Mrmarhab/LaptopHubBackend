package com.laptophub.laptophub_backend.address.controller;

import com.laptophub.laptophub_backend.address.dto.request.*;
import com.laptophub.laptophub_backend.address.dto.response.AddressResponse;
import com.laptophub.laptophub_backend.address.service.AddressService;
import com.laptophub.laptophub_backend.constant.ApiConstants;
import com.laptophub.laptophub_backend.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(ApiConstants.API_VERSION + "/addresses")
@PreAuthorize("hasRole('CUSTOMER')")
@Tag(name="Customer addresses")
public class AddressController {
    private final AddressService service;
    public AddressController(AddressService service) { this.service = service; }

    @GetMapping
    @Operation(summary="List own addresses, default first")
    public ResponseEntity<ApiResponse<List<AddressResponse>>> list() {
        return ok("Addresses retrieved", service.list());
    }
    @GetMapping("/{id}")
    @Operation(summary="Get own address")
    public ResponseEntity<ApiResponse<AddressResponse>> get(@PathVariable UUID id) {
        return ok("Address retrieved", service.get(id));
    }
    @PostMapping
    @Operation(summary="Create delivery address")
    public ResponseEntity<ApiResponse<AddressResponse>> create(@Valid @RequestBody CreateAddressRequest request) {
        AddressResponse saved = service.create(request);
        return ResponseEntity.created(URI.create(ApiConstants.API_VERSION + "/addresses/" + saved.id()))
                .cacheControl(CacheControl.noStore()).body(ApiResponse.success("Address created", saved));
    }
    @PutMapping("/{id}")
    @Operation(summary="Replace own address details")
    public ResponseEntity<ApiResponse<AddressResponse>> update(@PathVariable UUID id,
            @Valid @RequestBody UpdateAddressRequest request) {
        return ok("Address updated", service.update(id, request));
    }
    @PatchMapping("/{id}/default")
    @Operation(summary="Set own default address")
    public ResponseEntity<ApiResponse<AddressResponse>> setDefault(@PathVariable UUID id) {
        return ok("Default address updated", service.setDefault(id));
    }
    @DeleteMapping("/{id}")
    @Operation(summary="Delete own address")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(ApiResponse.success("Address deleted"));
    }
    private <T> ResponseEntity<ApiResponse<T>> ok(String message,T data) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(ApiResponse.success(message,data));
    }
}
