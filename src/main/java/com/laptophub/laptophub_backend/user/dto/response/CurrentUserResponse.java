package com.laptophub.laptophub_backend.user.dto.response;

import com.laptophub.laptophub_backend.auth.enums.Role;
import java.util.UUID;

public record CurrentUserResponse(UUID id, String email, String phoneNumber, Role role,
                                  boolean emailVerified, boolean phoneVerified,
                                  boolean profileComplete, UserProfileResponse profile) {}
