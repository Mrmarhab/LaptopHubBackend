package com.laptophub.laptophub_backend.user.dto.response;

import java.time.Instant;
import java.util.UUID;

public record UserProfileResponse(UUID id, String firstName, String lastName,
                                  Instant createdAt, Instant updatedAt, Long version) {}
