package com.laptophub.laptophub_backend.security.jwt;

import com.laptophub.laptophub_backend.auth.entity.UserAccount;
import com.laptophub.laptophub_backend.auth.enums.Role;
import com.laptophub.laptophub_backend.auth.repository.RefreshSessionRepository;
import com.laptophub.laptophub_backend.auth.repository.UserAccountRepository;
import com.laptophub.laptophub_backend.security.config.JwtConfig;
import com.laptophub.laptophub_backend.security.config.SecurityProperties;
import com.laptophub.laptophub_backend.security.principal.CustomUserDetails;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;

import java.time.Duration;
import java.time.Instant;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtServiceTest {

    private static final UUID ACCOUNT_ID =
            UUID.randomUUID();

    private static final UUID SESSION_ID =
            UUID.randomUUID();

    private static RSAPublicKey publicKey;
    private static RSAPrivateKey privateKey;

    private UserAccountRepository repository;
    private RefreshSessionRepository sessionRepository;

    private UserAccount account;
    private CustomUserDetails principal;

    private JwtEncoder encoder;
    private JwtDecoder decoder;
    private JwtService jwtService;

    @BeforeAll
    static void generateRsaKeys() throws Exception {

        KeyPairGenerator generator =
                KeyPairGenerator.getInstance("RSA");

        generator.initialize(2048);

        KeyPair keyPair = generator.generateKeyPair();

        publicKey = (RSAPublicKey) keyPair.getPublic();

        privateKey = (RSAPrivateKey) keyPair.getPrivate();
    }

    @BeforeEach
    void setUp() {

        SecurityProperties properties =
                new SecurityProperties(
                        12,
                        15,
                        72,
                        "laptophub",
                        "laptophub-api",
                        Duration.ofMinutes(15),
                        Duration.ofDays(7),
                        6,
                        Duration.ofMinutes(5),
                        5,
                        Duration.ofSeconds(60),
                        Duration.ofHours(24),
                        Duration.ofMinutes(15),
                        5,
                        Duration.ofMinutes(15)
                );

        repository =
                mock(UserAccountRepository.class);

        sessionRepository =
                mock(RefreshSessionRepository.class);

        account = mock(UserAccount.class);

        when(account.getId())
                .thenReturn(ACCOUNT_ID);

        when(account.getEmail())
                .thenReturn("customer@example.com");

        when(account.getPasswordHash())
                .thenReturn("mock-password-hash");

        when(account.getRole())
                .thenReturn(Role.CUSTOMER);

        when(account.isEnabled())
                .thenReturn(true);

        when(account.getCredentialVersion())
                .thenReturn(0L);

        when(repository.findById(ACCOUNT_ID))
                .thenReturn(Optional.of(account));

        when(sessionRepository.existsActiveSession(
                eq(SESSION_ID),
                eq(ACCOUNT_ID),
                eq(0L),
                any(Instant.class)
        )).thenReturn(true);

        principal = new CustomUserDetails(account);

        JwtConfig config = new JwtConfig();

        encoder = config.jwtEncoder(
                publicKey,
                privateKey
        );

        JwtAccountValidator accountValidator =
                new JwtAccountValidator(
                        repository,
                        properties,
                        sessionRepository
                );

        decoder = config.jwtDecoder(
                publicKey,
                properties,
                accountValidator
        );

        jwtService = new JwtService(
                encoder,
                properties
        );
    }

    @Test
    void shouldGenerateAndValidateToken() {

        String token = generateToken();

        assertNotNull(token);

        Jwt jwt = decoder.decode(token);

        assertEquals(
                ACCOUNT_ID.toString(),
                jwt.getSubject()
        );

        assertEquals(
                SESSION_ID.toString(),
                jwt.getClaimAsString("sid")
        );

        assertEquals(
                "CUSTOMER",
                jwt.getClaimAsString("role")
        );

        assertEquals(
                "laptophub",
                jwt.getClaimAsString("iss")
        );

        assertTrue(
                jwt.getAudience()
                        .contains("laptophub-api")
        );

        assertEquals(
                "access",
                jwt.getClaimAsString("token_type")
        );

        assertEquals(
                0L,
                ((Number) jwt.getClaims().get(
                        "credential_version"
                )).longValue()
        );

        assertNotNull(jwt.getIssuedAt());
        assertNotNull(jwt.getNotBefore());
        assertNotNull(jwt.getExpiresAt());
        assertNotNull(jwt.getId());

        assertEquals(
                900L,
                Duration.between(
                        jwt.getIssuedAt(),
                        jwt.getExpiresAt()
                ).toSeconds()
        );
    }

    @Test
    void shouldGenerateUniqueTokens() {

        assertNotEquals(
                generateToken(),
                generateToken()
        );
    }

    @Test
    void shouldRejectDisabledAccount() {

        String token = generateToken();

        when(account.isEnabled())
                .thenReturn(false);

        assertThrows(
                JwtException.class,
                () -> decoder.decode(token)
        );
    }

    @Test
    void shouldRejectDeletedAccount() {

        String token = generateToken();

        when(repository.findById(ACCOUNT_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                JwtException.class,
                () -> decoder.decode(token)
        );
    }

    @Test
    void shouldRejectChangedCredentialVersion() {

        String token = generateToken();

        when(account.getCredentialVersion())
                .thenReturn(1L);

        assertThrows(
                JwtException.class,
                () -> decoder.decode(token)
        );
    }

    @Test
    void shouldRejectChangedRole() {

        String token = generateToken();

        when(account.getRole())
                .thenReturn(Role.ADMIN);

        assertThrows(
                JwtException.class,
                () -> decoder.decode(token)
        );
    }

    @Test
    void shouldRejectModifiedSignature() {

        String token = generateToken();

        String[] parts = token.split("\\.");

        char original =
                parts[2].charAt(0);

        char replacement =
                original == 'A' ? 'B' : 'A';

        parts[2] =
                replacement + parts[2].substring(1);

        String modifiedToken =
                String.join(".", parts);

        assertThrows(
                JwtException.class,
                () -> decoder.decode(modifiedToken)
        );
    }

    @Test
    void shouldRejectExpiredToken() {

        Instant issuedAt =
                Instant.now().minusSeconds(1000);

        String token = createToken(
                "laptophub",
                "laptophub-api",
                issuedAt,
                issuedAt.plusSeconds(900)
        );

        assertThrows(
                JwtException.class,
                () -> decoder.decode(token)
        );
    }

    @Test
    void shouldRejectIncorrectAudience() {

        Instant now = Instant.now();

        String token = createToken(
                "laptophub",
                "incorrect-audience",
                now,
                now.plusSeconds(900)
        );

        assertThrows(
                JwtException.class,
                () -> decoder.decode(token)
        );
    }

    @Test
    void shouldRejectIncorrectIssuer() {

        Instant now = Instant.now();

        String token = createToken(
                "incorrect-issuer",
                "laptophub-api",
                now,
                now.plusSeconds(900)
        );

        assertThrows(
                JwtException.class,
                () -> decoder.decode(token)
        );
    }

    @Test
    void shouldReturnAccessTokenExpirationSeconds() {

        assertEquals(
                900L,
                jwtService.getAccessTokenExpirationSeconds()
        );
    }

    @Test
    void shouldExecuteAccountValidation() {

        String token = generateToken();

        clearInvocations(
                repository,
                sessionRepository
        );

        decoder.decode(token);

        verify(repository, atLeastOnce())
                .findById(ACCOUNT_ID);

        verify(sessionRepository, atLeastOnce())
                .existsActiveSession(
                        eq(SESSION_ID),
                        eq(ACCOUNT_ID),
                        eq(0L),
                        any(Instant.class)
                );

        // Confirm that the same signed token is rejected
        // when its associated session becomes inactive.

        when(sessionRepository.existsActiveSession(
                eq(SESSION_ID),
                eq(ACCOUNT_ID),
                eq(0L),
                any(Instant.class)
        )).thenReturn(false);

        assertThrows(
                JwtException.class,
                () -> decoder.decode(token)
        );
    }

    private String generateToken() {

        return jwtService.generateAccessToken(
                principal,
                SESSION_ID
        );
    }

    private String createToken(
            String issuer,
            String audience,
            Instant issuedAt,
            Instant expiresAt
    ) {

        JwtClaimsSet claims = JwtClaimsSet.builder()

                .issuer(issuer)

                .subject(ACCOUNT_ID.toString())

                .audience(List.of(audience))

                .issuedAt(issuedAt)

                .notBefore(issuedAt)

                .expiresAt(expiresAt)

                .id(UUID.randomUUID().toString())

                .claim(
                        "sid",
                        SESSION_ID.toString()
                )

                .claim("role", "CUSTOMER")

                .claim("credential_version", 0L)

                .claim("token_type", "access")

                .build();

        JwsHeader header = JwsHeader
                .with(SignatureAlgorithm.RS256)
                .type("JWT")
                .build();

        return encoder.encode(
                JwtEncoderParameters.from(
                        header,
                        claims
                )
        ).getTokenValue();
    }
}