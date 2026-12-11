package com.laptophub.laptophub_backend.user.service;

import com.laptophub.laptophub_backend.auth.entity.UserAccount;
import com.laptophub.laptophub_backend.auth.enums.Role;
import com.laptophub.laptophub_backend.auth.repository.RefreshSessionRepository;
import com.laptophub.laptophub_backend.auth.repository.UserAccountRepository;

import com.laptophub.laptophub_backend.exception.*;
import com.laptophub.laptophub_backend.enums.ErrorCode;

import com.laptophub.laptophub_backend.pagination.PageResponse;
import com.laptophub.laptophub_backend.pagination.PaginationUtils;

import com.laptophub.laptophub_backend.security.principal.AuthenticatedUser;
import com.laptophub.laptophub_backend.security.service.CurrentUserService;
import com.laptophub.laptophub_backend.security.service.PasswordService;

import com.laptophub.laptophub_backend.user.audit.AdminAccountAction;
import com.laptophub.laptophub_backend.user.audit.AdminAccountAuditWriter;

import com.laptophub.laptophub_backend.user.dto.request.CreateDeliveryStaffRequest;
import com.laptophub.laptophub_backend.user.dto.response.AdminUserResponse;

import com.laptophub.laptophub_backend.user.entity.UserProfile;
import com.laptophub.laptophub_backend.user.repository.AdminUserReadRepository;
import com.laptophub.laptophub_backend.user.repository.UserProfileRepository;

import com.laptophub.laptophub_backend.user.validation.ProfileNameRules;
import com.laptophub.laptophub_backend.address.validation.AddressRules;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.sql.SQLException;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Service
@Validated
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserService {

    private static final int MAX_SEARCH_LENGTH = 100;

    private static final long MAX_PAGE_OFFSET = 100_000L;

    private final UserAccountRepository accounts;

    private final UserProfileRepository profiles;

    private final RefreshSessionRepository sessions;

    private final AdminUserReadRepository reads;

    private final CurrentUserService current;

    private final PasswordService passwords;

    private final PaginationUtils pagination;

    private final AdminAccountAuditWriter audit;

    // ==================================================
    // CONSTRUCTOR
    // ==================================================

    public AdminUserService(
            UserAccountRepository accounts,
            UserProfileRepository profiles,
            RefreshSessionRepository sessions,
            AdminUserReadRepository reads,
            CurrentUserService current,
            PasswordService passwords,
            PaginationUtils pagination,
            AdminAccountAuditWriter audit
    ) {

        this.accounts = accounts;
        this.profiles = profiles;
        this.sessions = sessions;
        this.reads = reads;
        this.current = current;
        this.passwords = passwords;
        this.pagination = pagination;
        this.audit = audit;
    }

    // ==================================================
    // LIST MANAGED USERS
    // ==================================================

    @Transactional(readOnly = true)
    public PageResponse<AdminUserResponse> list(
            String search,
            Role role,
            Boolean enabled,
            Integer page,
            Integer size,
            String sortBy,
            String sortDirection
    ) {

        // Validate authenticated administrator

        admin(false);

        // Administrator accounts cannot be managed
        // through these endpoints

        if (role == Role.ADMIN) {

            throw new BadRequestException(
                    "INVALID_MANAGED_ROLE",
                    "Only customers and delivery staff can be managed"
            );
        }

        // Normalize search query

        String query = search == null
                ? null
                : search.strip();

        // Validate search query

        if (query != null
                && (
                query.length() > MAX_SEARCH_LENGTH
                        || query.codePoints()
                        .anyMatch(Character::isISOControl)
        )) {

            throw new BadRequestException(
                    "INVALID_SEARCH",
                    "Search must contain at most 100 characters "
                            + "and no control characters"
            );
        }

        // Validate pagination and sorting

        var pageable = pagination.createPageable(
                page,
                size,
                sortBy,
                sortDirection,
                AdminUserReadRepository.SORT_FIELDS,
                "createdAt",
                "id"
        );

        // Prevent excessively expensive offset queries

        if (pageable.getOffset() > MAX_PAGE_OFFSET) {

            throw new BadRequestException(
                    "INVALID_PAGE_OFFSET",
                    "Requested page is too deep"
            );
        }

        // Execute optimized database projection

        return PageResponse.from(
                reads.search(
                        query,
                        role,
                        enabled,
                        pageable
                )
        );
    }

    // ==================================================
    // GET INDIVIDUAL MANAGED USER
    // ==================================================

    @Transactional(readOnly = true)
    public AdminUserResponse get(UUID id) {

        admin(false);

        return response(id);
    }

    // ==================================================
    // CREATE DELIVERY STAFF ACCOUNT
    // ==================================================

    @Transactional
    public AdminUserResponse createDeliveryStaff(
            @NotNull @Valid CreateDeliveryStaffRequest request
    ) {

        // Authenticate and lock administrator account

        UUID actor = admin(true);

        // Validate password confirmation

        if (!Objects.equals(
                request.password(),
                request.confirmPassword()
        )) {

            throw new BadRequestException(
                    "PASSWORD_MISMATCH",
                    "Passwords do not match"
            );
        }

        // Normalize email

        String email = request.email()
                .strip()
                .toLowerCase(Locale.ROOT);

        // Prevent duplicate accounts

        if (accounts.existsByEmail(email)) {

            throw emailUnavailable();
        }

        // Normalize staff information

        String phone = AddressRules.normalizePhone(
                request.phoneNumber()
        );

        String firstName = ProfileNameRules.normalize(
                request.firstName()
        );

        String lastName = ProfileNameRules.normalize(
                request.lastName()
        );

        // Validate and hash password using existing service

        String passwordHash = passwords.encodePassword(
                request.password()
        );

        // Create account with fixed DELIVERY_STAFF role

        UserAccount staff = UserAccount.createDeliveryStaff(
                email,
                passwordHash,
                phone
        );

        try {

            accounts.saveAndFlush(staff);

        } catch (DataIntegrityViolationException exception) {

            // Handle concurrent duplicate email creation

            if (isUniqueViolation(exception)) {

                throw emailUnavailable();
            }

            throw exception;
        }

        // Create staff profile in the same transaction

        UserProfile profile = UserProfile.create(
                staff.getId(),
                firstName,
                lastName
        );

        profiles.saveAndFlush(profile);

        // Record administrator action

        audit.record(
                actor,
                staff.getId(),
                AdminAccountAction.DELIVERY_STAFF_CREATED
        );

        // Return safe account projection

        return response(staff.getId());
    }

    // ==================================================
    // ENABLE USER ACCOUNT
    // ==================================================

    @Transactional
    public AdminUserResponse enable(UUID id) {

        return changeStatus(id, true);
    }

    // ==================================================
    // DISABLE USER ACCOUNT
    // ==================================================

    @Transactional
    public AdminUserResponse disable(UUID id) {

        return changeStatus(id, false);
    }

    // ==================================================
    // CHANGE ACCOUNT STATUS
    // ==================================================

    private AdminUserResponse changeStatus(
            UUID id,
            boolean enable
    ) {

        // Authenticate administrator

        UUID actor = admin(true);

        // Prevent administrator self-management

        if (actor.equals(id)) {

            throw notFound();
        }

        // Lock target account

        UserAccount target = accounts
                .findByIdForUpdate(id)
                .orElseThrow(this::notFound);

        // Protect administrator accounts

        if (target.getRole() != Role.CUSTOMER
                && target.getRole() != Role.DELIVERY_STAFF) {

            throw notFound();
        }

        // Idempotent account status operations

        if (target.isEnabled() == enable) {

            return response(id);
        }

        // Change account status

        if (enable) {

            target.enable();

        } else {

            target.disable();
        }

        // Persist account and credential version changes

        accounts.saveAndFlush(target);

        // Revoke all sessions when disabling an account

        if (!enable) {

            sessions.revokeAllSessions(
                    id,
                    Instant.now()
            );
        }

        // Record administrator action

        audit.record(
                actor,
                id,
                enable
                        ? AdminAccountAction.ACCOUNT_ENABLED
                        : AdminAccountAction.ACCOUNT_DISABLED
        );

        return response(id);
    }

    // ==================================================
    // VALIDATE ADMINISTRATOR
    // ==================================================

    private UUID admin(boolean write) {

        AuthenticatedUser actor =
                current.getCurrentUser();

        // Validate administrator role

        if (actor.role() != Role.ADMIN) {

            throw new ForbiddenException(
                    "Administrator access required"
            );
        }

        // Lock administrator for write operations

        UserAccount account = (
                write
                        ? accounts.findByIdForUpdate(
                        actor.accountId()
                )
                        : accounts.findById(
                        actor.accountId()
                )
        ).orElseThrow(this::invalidSession);

        // Validate current account security state

        if (!account.isEnabled()
                || account.getRole() != Role.ADMIN
                || account.getCredentialVersion()
                != actor.credentialVersion()) {

            throw invalidSession();
        }

        return actor.accountId();
    }

    // ==================================================
    // SAFE RESPONSE PROJECTION
    // ==================================================

    private AdminUserResponse response(UUID id) {

        return reads.findManaged(id)
                .orElseThrow(this::notFound);
    }

    // ==================================================
    // RESOURCE NOT FOUND EXCEPTION
    // ==================================================

    private ResourceNotFoundException notFound() {

        return new ResourceNotFoundException(
                "MANAGED_USER_NOT_FOUND",
                "Managed user not found"
        );
    }

    // ==================================================
    // INVALID SESSION EXCEPTION
    // ==================================================

    private UnauthorizedException invalidSession() {

        return new UnauthorizedException(
                ErrorCode.INVALID_SESSION,
                "Authentication session is invalid"
        );
    }

    // ==================================================
    // EMAIL CONFLICT EXCEPTION
    // ==================================================

    private ConflictException emailUnavailable() {

        return new ConflictException(
                "EMAIL_UNAVAILABLE",
                "Email is unavailable"
        );
    }

    // ==================================================
    // POSTGRESQL UNIQUE CONSTRAINT DETECTION
    // ==================================================

    private static boolean isUniqueViolation(
            Throwable error
    ) {

        for (
                Throwable cause = error;
                cause != null;
                cause = cause.getCause()
        ) {

            if (cause instanceof SQLException sqlException
                    && "23505".equals(
                    sqlException.getSQLState()
            )) {

                return true;
            }
        }

        return false;
    }
}