package com.laptophub.laptophub_backend.user.dto.request;

import com.laptophub.laptophub_backend.user.validation.ValidProfileName;

public record UpdateProfileRequest(@ValidProfileName String firstName, @ValidProfileName String lastName) {}
