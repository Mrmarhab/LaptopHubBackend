package com.laptophub.laptophub_backend.user.dto.request;

import jakarta.validation.constraints.*;
import com.fasterxml.jackson.annotation.JsonProperty;
public record ConfirmPhoneChangeRequest(@NotBlank @Pattern(regexp="^[0-9]{6}$") @JsonProperty(access=JsonProperty.Access.WRITE_ONLY) String otp, @NotBlank @Size(max=72) @JsonProperty(access=JsonProperty.Access.WRITE_ONLY) String currentPassword) { @Override public String toString(){ return "ConfirmPhoneChangeRequest[REDACTED]"; } }
