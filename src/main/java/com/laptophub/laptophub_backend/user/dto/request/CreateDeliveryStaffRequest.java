package com.laptophub.laptophub_backend.user.dto.request;


import com.fasterxml.jackson.annotation.JsonProperty;
import com.laptophub.laptophub_backend.user.validation.ValidProfileName;
import com.laptophub.laptophub_backend.validation.annotation.ValidPhoneNumber;
import jakarta.validation.constraints.*;

public record CreateDeliveryStaffRequest(
        @NotBlank @Email @Size(max=254) String email,
        @NotBlank @ValidPhoneNumber String phoneNumber,
        @ValidProfileName String firstName,
        @ValidProfileName String lastName,
        @NotBlank @Size(max=72) @JsonProperty(access=JsonProperty.Access.WRITE_ONLY) String password,
        @NotBlank @Size(max=72) @JsonProperty(access=JsonProperty.Access.WRITE_ONLY) String confirmPassword) {
    @Override public String toString() { return "CreateDeliveryStaffRequest[REDACTED]"; }
}
