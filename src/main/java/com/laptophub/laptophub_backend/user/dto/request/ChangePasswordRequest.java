package com.laptophub.laptophub_backend.user.dto.request;

import jakarta.validation.constraints.*;
import com.fasterxml.jackson.annotation.JsonProperty;
public record ChangePasswordRequest(@NotBlank @Size(max=72) @JsonProperty(access=JsonProperty.Access.WRITE_ONLY) String currentPassword, @NotBlank @Size(max=72) @JsonProperty(access=JsonProperty.Access.WRITE_ONLY) String newPassword, @NotBlank @Size(max=72) @JsonProperty(access=JsonProperty.Access.WRITE_ONLY) String confirmPassword) { @Override public String toString(){ return "ChangePasswordRequest[REDACTED]"; } }
