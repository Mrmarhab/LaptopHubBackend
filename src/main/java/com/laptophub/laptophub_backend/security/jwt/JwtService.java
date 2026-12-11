package com.laptophub.laptophub_backend.security.jwt;

import com.laptophub.laptophub_backend.security.config.SecurityProperties;
import com.laptophub.laptophub_backend.security.principal.CustomUserDetails;

import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;

import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class JwtService {

    private final JwtEncoder jwtEncoder;

    private final SecurityProperties properties;

    public JwtService(
            JwtEncoder jwtEncoder,
            SecurityProperties properties
    ) {

        this.jwtEncoder = jwtEncoder;
        this.properties = properties;
    }

    public String generateAccessToken(
            CustomUserDetails principal,
            UUID sessionId
    ) {

        Objects.requireNonNull(principal);

        Objects.requireNonNull(sessionId);

        Objects.requireNonNull(principal.getId());

        if (!principal.isEnabled()) {

            throw new IllegalStateException(
                    "Cannot generate token for disabled account"
            );
        }

        Instant now = Instant.now();

        Instant expiresAt = now.plus(
                properties.accessTokenExpiration()
        );

        JwtClaimsSet claims = JwtClaimsSet.builder()

                .issuer(properties.jwtIssuer())

                .subject(principal.getId().toString())

                .audience(
                        List.of(properties.jwtAudience())
                )

                .issuedAt(now)

                .notBefore(now)

                .expiresAt(expiresAt)

                .id(UUID.randomUUID().toString())

                .claim(
                        "sid",
                        sessionId.toString()
                )

                .claim(
                        "role",
                        principal.getRole().name()
                )

                .claim(
                        "credential_version",
                        principal.getCredentialVersion()
                )

                .claim("token_type", "access")

                .build();

        JwsHeader header = JwsHeader
                .with(SignatureAlgorithm.RS256)
                .type("JWT")
                .build();

        return jwtEncoder.encode(
                JwtEncoderParameters.from(
                        header,
                        claims
                )
        ).getTokenValue();
    }

    public long getAccessTokenExpirationSeconds() {

        return properties.accessTokenExpiration()
                .toSeconds();
    }
}