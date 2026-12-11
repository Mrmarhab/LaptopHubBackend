package com.laptophub.laptophub_backend.security.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration(proxyBeanMethods = false)
public class PasswordConfig {

    @Bean
    public PasswordEncoder passwordEncoder(
            SecurityProperties securityProperties
    ) {

        return new BCryptPasswordEncoder(
                securityProperties.bcryptStrength()
        );
    }
}