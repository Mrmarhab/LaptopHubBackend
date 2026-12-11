package com.laptophub.laptophub_backend.security.config;

import com.laptophub.laptophub_backend.security.jwt.JwtAccountValidator;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import java.io.IOException;
import java.io.InputStream;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;

@Configuration(proxyBeanMethods = false)
public class JwtConfig {

    @Bean
    public RSAPrivateKey jwtPrivateKey(
            @Value("${app.security.jwt-private-key}")
            Resource resource
    ) throws IOException {

        try (InputStream input = resource.getInputStream()) {

            return RsaKeyConverters.pkcs8()
                    .convert(input);
        }
    }

    @Bean
    public RSAPublicKey jwtPublicKey(
            @Value("${app.security.jwt-public-key}")
            Resource resource
    ) throws IOException {

        try (InputStream input = resource.getInputStream()) {

            return RsaKeyConverters.x509()
                    .convert(input);
        }
    }

    @Bean
    public JwtEncoder jwtEncoder(
            RSAPublicKey publicKey,
            RSAPrivateKey privateKey
    ) {

        if (!publicKey.getModulus()
                .equals(privateKey.getModulus())) {

            throw new IllegalStateException(
                    "JWT RSA keys do not match"
            );
        }

        if (publicKey.getModulus().bitLength() < 2048) {

            throw new IllegalStateException(
                    "JWT RSA key must be at least 2048 bits"
            );
        }

        return NimbusJwtEncoder
                .withKeyPair(publicKey, privateKey)
                .build();
    }

    @Bean
    public JwtDecoder jwtDecoder(
            RSAPublicKey publicKey,
            SecurityProperties properties,
            JwtAccountValidator accountValidator
    ) {

        NimbusJwtDecoder decoder =
                NimbusJwtDecoder
                        .withPublicKey(publicKey)
                        .signatureAlgorithm(
                                SignatureAlgorithm.RS256
                        )
                        .build();

        // Timestamp validation
        OAuth2TokenValidator<Jwt> timestampValidator =
                new JwtTimestampValidator(
                        Duration.ofSeconds(30)
                );

        // Issuer validation
        OAuth2TokenValidator<Jwt> issuerValidator =
                new JwtIssuerValidator(
                        properties.jwtIssuer()
                );

        // Combine all required validators
        OAuth2TokenValidator<Jwt> combinedValidator =
                new DelegatingOAuth2TokenValidator<>(
                        timestampValidator,
                        issuerValidator,
                        accountValidator
                );

        // Register validators on the decoder
        decoder.setJwtValidator(combinedValidator);

        // Return the same configured decoder
        return decoder;
    }
}