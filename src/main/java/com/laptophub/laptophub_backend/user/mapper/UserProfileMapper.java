package com.laptophub.laptophub_backend.user.mapper;

import com.laptophub.laptophub_backend.auth.entity.UserAccount;
import com.laptophub.laptophub_backend.user.entity.UserProfile;
import com.laptophub.laptophub_backend.user.dto.response.*;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface UserProfileMapper {
    UserProfileResponse toProfileResponse(UserProfile profile);
    default CurrentUserResponse toCurrentUserResponse(UserAccount account, UserProfile profile) {
        return new CurrentUserResponse(account.getId(), account.getEmail(), account.getPhoneNumber(),
                account.getRole(), account.isEmailVerified(), account.isPhoneVerified(),
                profile != null, profile == null ? null : toProfileResponse(profile));
    }
}
