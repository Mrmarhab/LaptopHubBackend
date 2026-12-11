package com.laptophub.laptophub_backend.security.service;

import com.laptophub.laptophub_backend.auth.entity.UserAccount;
import com.laptophub.laptophub_backend.auth.repository.UserAccountRepository;
import com.laptophub.laptophub_backend.security.principal.CustomUserDetails;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class CustomUserDetailsService
        implements UserDetailsService {

    private final UserAccountRepository userAccountRepository;

    public CustomUserDetailsService(
            UserAccountRepository userAccountRepository
    ) {
        this.userAccountRepository = userAccountRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username)
            throws UsernameNotFoundException {

        if (username == null || username.isBlank()) {

            throw new UsernameNotFoundException(
                    "Invalid credentials"
            );
        }

        String normalizedEmail = username
                .strip()
                .toLowerCase(Locale.ROOT);

        UserAccount account = userAccountRepository
                .findByEmail(normalizedEmail)
                .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "Invalid credentials"
                        )
                );

        return new CustomUserDetails(account);
    }
}