package com.laptophub.laptophub_backend.user.dto.request;

import jakarta.validation.constraints.*;
import com.fasterxml.jackson.annotation.JsonProperty;
public record PhoneChangeRequest(@NotBlank @Size(max=72) @JsonProperty(access=JsonProperty.Access.WRITE_ONLY) String currentPassword, @NotBlank @Pattern(regexp="^(?:\\+94|0)7[0-9]{8}$") String phoneNumber) { @Override public String toString(){ return "PhoneChangeRequest[REDACTED]"; } }
