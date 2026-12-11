package com.laptophub.laptophub_backend.security.service;

import com.laptophub.laptophub_backend.auth.entity.UserAccount;
import com.laptophub.laptophub_backend.auth.repository.UserAccountRepository;
import com.laptophub.laptophub_backend.security.principal.CustomUserDetails;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CustomUserDetailsServiceTest {

    private UserAccountRepository repository;

    private CustomUserDetailsService service;

    @BeforeEach
    void setUp() {

        repository = mock(UserAccountRepository.class);

        service = new CustomUserDetailsService(repository);
    }

    @Test
    void shouldLoadExistingUser() {

        UserAccount account = UserAccount.createCustomer(
                "customer@example.com",
                "test-password-hash"
        );

        when(repository.findByEmail("customer@example.com"))
                .thenReturn(Optional.of(account));

        UserDetails result =
                service.loadUserByUsername(
                        "customer@example.com"
                );

        assertEquals(
                "customer@example.com",
                result.getUsername()
        );

        assertEquals(
                "test-password-hash",
                result.getPassword()
        );

        assertTrue(result.isEnabled());

        assertTrue(
                result.getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                authority.getAuthority()
                                        .equals("ROLE_CUSTOMER")
                        )
        );
    }

    @Test
    void shouldNormalizeEmail() {

        UserAccount account = UserAccount.createCustomer(
                "customer@example.com",
                "test-password-hash"
        );

        when(repository.findByEmail("customer@example.com"))
                .thenReturn(Optional.of(account));

        service.loadUserByUsername(
                "  CUSTOMER@EXAMPLE.COM  "
        );

        verify(repository)
                .findByEmail("customer@example.com");
    }

    @Test
    void shouldRejectMissingUser() {

        when(repository.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        assertThrows(
                UsernameNotFoundException.class,
                () -> service.loadUserByUsername(
                        "missing@example.com"
                )
        );
    }

    @Test
    void shouldRejectBlankEmail() {

        assertThrows(
                UsernameNotFoundException.class,
                () -> service.loadUserByUsername(" ")
        );

        verifyNoInteractions(repository);
    }

    @Test
    void shouldPreserveDisabledAccountStatus() {

        UserAccount account = UserAccount.createCustomer(
                "customer@example.com",
                "test-password-hash"
        );

        account.disable();

        when(repository.findByEmail("customer@example.com"))
                .thenReturn(Optional.of(account));

        UserDetails result =
                service.loadUserByUsername(
                        "customer@example.com"
                );

        assertFalse(result.isEnabled());
    }

    @Test
    void shouldEraseCredentials() {

        UserAccount account = UserAccount.createCustomer(
                "customer@example.com",
                "test-password-hash"
        );

        CustomUserDetails principal =
                new CustomUserDetails(account);

        principal.eraseCredentials();

        assertNull(principal.getPassword());

        assertEquals(
                "test-password-hash",
                account.getPasswordHash()
        );
    }
}