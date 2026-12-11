package com.laptophub.laptophub_backend.user.dto.request;

import jakarta.validation.constraints.*;
import com.fasterxml.jackson.annotation.JsonProperty;
public record ConfirmEmailChangeRequest(@NotBlank @Pattern(regexp="^[A-Za-z0-9_-]{43}$") @JsonProperty(access=JsonProperty.Access.WRITE_ONLY) String token, @NotBlank @Size(max=72) @JsonProperty(access=JsonProperty.Access.WRITE_ONLY) String currentPassword) { @Override public String toString(){ return "ConfirmEmailChangeRequest[REDACTED]"; } }
