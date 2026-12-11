package com.laptophub.laptophub_backend.address.dto.request;
import com.laptophub.laptophub_backend.address.enums.AddressLabel;
import jakarta.validation.constraints.*;

public record CreateAddressRequest(
        @NotNull @Positive Short districtId,
        @NotNull AddressLabel label,
        @NotBlank @Size(min=2,max=150) String recipientName,
        @NotBlank @Pattern(regexp="^(?:\\+94|0)7[0-9]{8}$") String contactPhone,
        @NotBlank @Size(max=255) String addressLine1,
        @Size(max=255) String addressLine2,
        @NotBlank @Size(max=100) String city,
        @NotBlank @Pattern(regexp="^[0-9]{5}$") String postalCode,
        @Size(max=500) String deliveryInstructions,
        Boolean defaultAddress
) {
    @Override public String toString() { return "CreateAddressRequest[REDACTED]"; }
}
