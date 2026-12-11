package com.laptophub.laptophub_backend.user.service;

import com.laptophub.laptophub_backend.auth.entity.UserAccount;
import com.laptophub.laptophub_backend.auth.enums.Role;
import com.laptophub.laptophub_backend.auth.repository.UserAccountRepository;
import com.laptophub.laptophub_backend.exception.BadRequestException;
import com.laptophub.laptophub_backend.exception.UnauthorizedException;
import com.laptophub.laptophub_backend.security.principal.AuthenticatedUser;
import com.laptophub.laptophub_backend.security.service.CurrentUserService;
import com.laptophub.laptophub_backend.user.dto.request.UpdateProfileRequest;
import com.laptophub.laptophub_backend.user.entity.UserProfile;
import com.laptophub.laptophub_backend.user.mapper.UserProfileMapper;
import com.laptophub.laptophub_backend.user.repository.UserProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;

class UserProfileServiceTest {
    private final UUID id = UUID.randomUUID();
    private final UserAccountRepository accounts = mock(UserAccountRepository.class);
    private final UserProfileRepository profiles = mock(UserProfileRepository.class);
    private final CurrentUserService currentUser = mock(CurrentUserService.class);
    private final UserAccount account = UserAccount.createCustomer("test@example.test", "hash");
    private final UserProfileService service = new UserProfileService(accounts, profiles, currentUser, Mappers.getMapper(UserProfileMapper.class));
    @BeforeEach void setup() {
        when(currentUser.getCurrentUser()).thenReturn(new AuthenticatedUser(id, UUID.randomUUID(), Role.CUSTOMER, 0));
    }
    @Test void missingProfileIsNotAnError() {
        when(accounts.findById(id)).thenReturn(Optional.of(account));
        when(profiles.findByUserAccountId(id)).thenReturn(Optional.empty());
        assertFalse(service.getCurrentProfile().profileComplete());
    }
    @Test void retrievesExistingProfile() {
        when(accounts.findById(id)).thenReturn(Optional.of(account));
        when(profiles.findByUserAccountId(id)).thenReturn(Optional.of(UserProfile.create(id, "Alex", "Perera")));
        assertEquals("Alex", service.getCurrentProfile().profile().firstName());
    }
    @Test void createsProfileForAuthenticatedAccount() {
        when(accounts.findByIdForUpdate(id)).thenReturn(Optional.of(account));
        when(profiles.findByUserAccountId(id)).thenReturn(Optional.empty());
        when(profiles.saveAndFlush(any(UserProfile.class))).thenAnswer(i -> i.getArgument(0));
        assertEquals("Alex", service.updateProfile(new UpdateProfileRequest(" Alex ", "Perera")).profile().firstName());
        var captor = org.mockito.ArgumentCaptor.forClass(UserProfile.class);
        verify(profiles).saveAndFlush(captor.capture());
        assertEquals(id, captor.getValue().getUserAccountId());
        verify(accounts).findByIdForUpdate(id);
    }
    @Test void updatesExistingProfile() {
        var profile = UserProfile.create(id, "Alex", "Perera");
        when(accounts.findByIdForUpdate(id)).thenReturn(Optional.of(account));
        when(profiles.findByUserAccountId(id)).thenReturn(Optional.of(profile));
        when(profiles.saveAndFlush(profile)).thenReturn(profile);
        assertEquals("Nimal", service.updateProfile(new UpdateProfileRequest("Nimal", "Perera")).profile().firstName());
        verify(profiles).saveAndFlush(profile);
    }
    @Test void rejectsInvalidNameBeforeDatabaseAccess() {
        assertThrows(BadRequestException.class, () -> service.updateProfile(new UpdateProfileRequest("A", "Perera")));
        verifyNoInteractions(accounts, profiles);
    }
    @Test void rejectsDisabledAccount() {
        account.disable();
        when(accounts.findByIdForUpdate(id)).thenReturn(Optional.of(account));
        assertThrows(UnauthorizedException.class, () -> service.updateProfile(new UpdateProfileRequest("Alex", "Perera")));
        verifyNoInteractions(profiles);
    }
    @Test void rejectsStaleCredentialVersion() {
        account.invalidateCredentials();
        when(accounts.findById(id)).thenReturn(Optional.of(account));
        assertThrows(UnauthorizedException.class, service::getCurrentProfile);
        verifyNoInteractions(profiles);
    }
    @Test void rejectsMissingAccount() {
        when(accounts.findById(id)).thenReturn(Optional.empty());
        assertThrows(UnauthorizedException.class, service::getCurrentProfile);
    }
    @Test void rejectsRoleMismatch() {
        when(currentUser.getCurrentUser()).thenReturn(new AuthenticatedUser(id, UUID.randomUUID(), Role.ADMIN, 0));
        when(accounts.findById(id)).thenReturn(Optional.of(account));
        assertThrows(UnauthorizedException.class, service::getCurrentProfile);
    }
}
