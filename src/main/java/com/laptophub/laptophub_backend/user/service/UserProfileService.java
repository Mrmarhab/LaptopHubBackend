package com.laptophub.laptophub_backend.user.service;

import com.laptophub.laptophub_backend.auth.entity.UserAccount;
import com.laptophub.laptophub_backend.auth.repository.UserAccountRepository;
import com.laptophub.laptophub_backend.enums.ErrorCode;
import com.laptophub.laptophub_backend.exception.UnauthorizedException;
import com.laptophub.laptophub_backend.security.principal.AuthenticatedUser;
import com.laptophub.laptophub_backend.security.service.CurrentUserService;
import com.laptophub.laptophub_backend.user.dto.request.UpdateProfileRequest;
import com.laptophub.laptophub_backend.user.dto.response.CurrentUserResponse;
import com.laptophub.laptophub_backend.user.entity.UserProfile;
import com.laptophub.laptophub_backend.user.mapper.UserProfileMapper;
import com.laptophub.laptophub_backend.user.repository.UserProfileRepository;
import com.laptophub.laptophub_backend.user.validation.ProfileNameRules;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserProfileService {

    private final UserAccountRepository accounts;
    private final UserProfileRepository profiles;
    private final CurrentUserService currentUser;
    private final UserProfileMapper mapper;

    public UserProfileService(
            UserAccountRepository accounts,
            UserProfileRepository profiles,
            CurrentUserService currentUser,
            UserProfileMapper mapper
    ) {

        this.accounts = accounts;
        this.profiles = profiles;
        this.currentUser = currentUser;
        this.mapper = mapper;
    }

    // ======================================================
    // GET CURRENT USER PROFILE
    // ======================================================

    @Transactional(readOnly = true)
    public CurrentUserResponse getCurrentProfile() {

        AuthenticatedUser actor =
                currentUser.getCurrentUser();

        UserAccount account = requireActive(
                accounts.findById(actor.accountId())
                        .orElseThrow(this::invalidSession),
                actor
        );

        UserProfile profile = profiles
                .findByUserAccountId(actor.accountId())
                .orElse(null);

        return mapper.toCurrentUserResponse(
                account,
                profile
        );
    }

    // ======================================================
    // CREATE OR UPDATE USER PROFILE
    // ======================================================

    @Transactional
    public CurrentUserResponse updateProfile(
            UpdateProfileRequest request
    ) {

        AuthenticatedUser actor =
                currentUser.getCurrentUser();

        String firstName = ProfileNameRules.normalize(
                request == null ? null : request.firstName()
        );

        String lastName = ProfileNameRules.normalize(
                request.lastName()
        );

        // Lock the account to prevent concurrent
        // duplicate profile creation.

        UserAccount account = requireActive(
                accounts.findByIdForUpdate(actor.accountId())
                        .orElseThrow(this::invalidSession),
                actor
        );

        UserProfile profile = profiles
                .findByUserAccountId(actor.accountId())
                .orElse(null);

        if (profile == null) {

            // Create a profile for the first time.

            profile = UserProfile.create(
                    actor.accountId(),
                    firstName,
                    lastName
            );

        } else {

            // Update the existing profile.

            profile.updateProfile(
                    firstName,
                    lastName
            );
        }

        // Flush changes so auditing timestamps and
        // the optimistic locking version are available.

        UserProfile savedProfile =
                profiles.saveAndFlush(profile);

        return mapper.toCurrentUserResponse(
                account,
                savedProfile
        );
    }

    // ======================================================
    // VALIDATE ACCOUNT SECURITY STATUS
    // ======================================================

    private UserAccount requireActive(
            UserAccount account,
            AuthenticatedUser actor
    ) {

        if (!account.isEnabled()
                || account.getCredentialVersion()
                != actor.credentialVersion()
                || account.getRole() != actor.role()) {

            throw invalidSession();
        }

        return account;
    }

    // ======================================================
    // INVALID SESSION EXCEPTION
    // ======================================================

    private UnauthorizedException invalidSession() {

        return new UnauthorizedException(
                ErrorCode.INVALID_SESSION,
                "Authentication session is invalid"
        );
    }
}