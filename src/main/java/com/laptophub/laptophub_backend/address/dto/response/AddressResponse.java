package com.laptophub.laptophub_backend.address.dto.response;
import com.laptophub.laptophub_backend.address.enums.AddressLabel;
import java.time.Instant;
import java.util.UUID;

public record AddressResponse(UUID id, Short districtId, AddressLabel label,
        String recipientName, String contactPhone, String addressLine1,
        String addressLine2, String city, String postalCode, String deliveryInstructions,
        boolean defaultAddress, Instant createdAt, Instant updatedAt, Long version) {
    @Override public String toString() { return "AddressResponse[REDACTED]"; }
}
