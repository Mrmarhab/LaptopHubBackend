package com.laptophub.laptophub_backend.user.dto.request;

import jakarta.validation.constraints.*;
import com.fasterxml.jackson.annotation.JsonProperty;
public record EmailChangeRequest(@NotBlank @Size(max=72) @JsonProperty(access=JsonProperty.Access.WRITE_ONLY) String currentPassword, @NotBlank @Email @Size(max=254) String email) { @Override public String toString(){ return "EmailChangeRequest[REDACTED]"; } }
