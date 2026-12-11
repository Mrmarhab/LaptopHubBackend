package com.laptophub.laptophub_backend.security.integration;

import com.laptophub.laptophub_backend.LaptopHubBackendApplication;
import com.laptophub.laptophub_backend.auth.provider.SmsProvider;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.PayloadApplicationEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.sql.DriverManager;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import static org.junit.jupiter.api.Assertions.*;

/** Shared real HTTP, JWT, JPA and Flyway fixture. No development database or external messaging. */
@SpringBootTest(classes = LaptopHubBackendApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(SecurityIntegrationSupport.CaptureConfig.class)
abstract class SecurityIntegrationSupport {
    static final String PASSWORD = "LaptopTestPassword@2026";
    static final String NEW_PASSWORD = "DifferentLaptopPassword@2026";
    static final String AUTH = "/api/v1/auth";
    static final JsonMapper JSON = JsonMapper.builder().build();
    static final AtomicInteger PHONE = new AtomicInteger(10000000);
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine")
            .withDatabaseName("laptophub_security_test")
            .withUsername("security_test").withPassword("container_test_only");
    private static final KeyPair KEYS;
    private static final Path PRIVATE_KEY, PUBLIC_KEY;
    static {
        try {
            POSTGRES.start();
            try (var connection = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                 var statement = connection.createStatement()) {
                statement.execute("CREATE SCHEMA laptophub");
            }
            var generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(3072);
            KEYS = generator.generateKeyPair();
            Path directory = Files.createTempDirectory("laptophub-test-keys-");
            directory.toFile().deleteOnExit();
            PRIVATE_KEY = directory.resolve("private.pem");
            PUBLIC_KEY = directory.resolve("public.pem");
            writePem(PRIVATE_KEY, "PRIVATE KEY", KEYS.getPrivate().getEncoded());
            writePem(PUBLIC_KEY, "PUBLIC KEY", KEYS.getPublic().getEncoded());
        } catch (Exception e) {
            POSTGRES.stop();
            throw new ExceptionInInitializerError(e);
        }
    }
    private static void writePem(Path file, String type, byte[] bytes) throws Exception {
        Files.writeString(file, "-----BEGIN " + type + "-----\n" +
                Base64.getMimeEncoder(64, new byte[]{'\n'}).encodeToString(bytes) +
                "\n-----END " + type + "-----\n");
        file.toFile().deleteOnExit();
    }
    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("management.health.mail.enabled", () -> false);
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.flyway.url", POSTGRES::getJdbcUrl);
        registry.add("spring.flyway.user", POSTGRES::getUsername);
        registry.add("spring.flyway.password", POSTGRES::getPassword);
        registry.add("spring.flyway.enabled", () -> true);
        registry.add("spring.flyway.schemas", () -> "laptophub");
        registry.add("spring.flyway.default-schema", () -> "laptophub");
        registry.add("spring.jpa.properties.hibernate.default_schema", () -> "laptophub");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        registry.add("spring.sql.init.mode", () -> "never");
        registry.add("server.address", () -> "127.0.0.1");
        registry.add("server.ssl.enabled", () -> false);
        registry.add("app.security.jwt-private-key", () -> PRIVATE_KEY.toUri().toString());
        registry.add("app.security.jwt-public-key", () -> PUBLIC_KEY.toUri().toString());
        registry.add("app.security.jwt-issuer", () -> "laptophub");
        registry.add("app.security.jwt-audience", () -> "laptophub-api");
        registry.add("app.security.otp-hmac-key", () -> Base64.getEncoder().encodeToString(new byte[32]));
        registry.add("app.security.bcrypt-strength", () -> 10);
        registry.add("app.security.login-max-attempts", () -> 5);
        registry.add("app.security.login-attempt-window", () -> "15m");
        registry.add("app.security.swagger-public", () -> false);
        registry.add("app.security.rate-limit.enabled", () -> true);
        // Shared loopback IP: keep IP budgets high while testing account-level controls.
        for (String property : new String[]{"general-per-minute", "login-per-minute", "registration-per-hour",
                "forgot-password-per-hour", "password-reset-per-minute", "refresh-per-minute", "email-request-per-hour",
                "email-verify-per-minute", "phone-request-per-hour", "phone-verify-per-minute"}) {
            registry.add("app.security.rate-limit." + property, () -> 10000);
        }
        registry.add("app.sms.local-enabled", () -> true);
        registry.add("app.mail.from", () -> "no-reply@example.test");
        registry.add("app.mail.verification-url", () -> "http://localhost:5173/verify-email");
        registry.add("app.mail.password-reset-url", () -> "http://localhost:5173/reset-password");
        registry.add("app.cors.allowed-origins", () -> "http://localhost:5173");
        registry.add("logging.level.com.laptophub", () -> "WARN");
        registry.add("logging.level.org.springframework.security", () -> "WARN");
    }
    @LocalServerPort int port;
    @Autowired JdbcTemplate jdbc;
    @Autowired CapturedEvents events;
    @MockitoBean JavaMailSender mailSender;
    @MockitoBean SmsProvider smsProvider;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    @BeforeEach void assertDatabaseIsolation() {
        assertEquals("laptophub_security_test", jdbc.queryForObject("SELECT current_database()", String.class));
    }
    record Reply(int status, JsonNode json, HttpResponse<String> response) {
        void expect(int expected) { assertEquals(expected, status, "Unexpected HTTP status"); }
        JsonNode data() { return json.path("data"); }
        String code() { return json.path("code").asText(); }
        String header(String name) { return response.headers().firstValue(name).orElse(""); }
    }
    record Account(UUID id, String email, String phone) {}
    record Session(String access, String refresh) {}
    Reply request(String method, String path, String token, Map<String, ?> body, Map<String,String> headers) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path)).timeout(Duration.ofSeconds(30));
        if (token != null) builder.header("Authorization", "Bearer " + token);
        headers.forEach(builder::header);
        if (body == null) builder.method(method, HttpRequest.BodyPublishers.noBody());
        else builder.header("Content-Type", "application/json").method(method, HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)));
        var response = http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        String raw = response.body();
        JsonNode json = raw.isBlank() || !response.headers().firstValue("Content-Type").orElse("").contains("json")
                ? JSON.createObjectNode() : JSON.readTree(raw);
        return new Reply(response.statusCode(), json, response);
    }
    Reply post(String path, Map<String,?> body) throws Exception { return request("POST", AUTH + path, null, body, Map.of()); }
    Reply postAuth(String path, String token, Map<String,?> body) throws Exception { return request("POST", AUTH + path, token, body, Map.of()); }
    Reply get(String path, String token) throws Exception { return request("GET", path, token, null, Map.of()); }
    Map<String,String> registration(String email, String phone) { return Map.of("email",email,"phoneNumber",phone,"password",PASSWORD,"confirmPassword",PASSWORD); }
    Account register() throws Exception {
        String email = UUID.randomUUID() + "@example.test";
        String phone = "+947" + PHONE.getAndIncrement();
        Reply reply = post("/register", registration(email,phone));
        reply.expect(201);
        return new Account(UUID.fromString(reply.data().path("id").asText()), email, phone);
    }
    Reply loginReply(Account account, String password) throws Exception { return post("/login", Map.of("email",account.email(),"password",password)); }
    Session login(Account account) throws Exception { return session(loginReply(account,PASSWORD)); }
    Session session(Reply reply) {
        reply.expect(200);
        String access = reply.data().path("accessToken").asText(), refresh = reply.data().path("refreshToken").asText();
        assertFalse(access.isBlank()); assertFalse(refresh.isBlank());
        return new Session(access,refresh);
    }
    Reply refresh(String token) throws Exception { return post("/refresh", Map.of("refreshToken", token)); }
    void verifyEmailFixture(Account account) {
        assertEquals(1,jdbc.update("UPDATE laptophub.user_accounts SET email_verified_at=now() WHERE id=?",account.id()));
    }
    String captured(String event, String recipient) { return events.take(event, recipient); }
    String resign(String token, Consumer<tools.jackson.databind.node.ObjectNode> mutation) throws Exception {
        String[] parts = token.split("\\.");
        var payload = (tools.jackson.databind.node.ObjectNode) JSON.readTree(Base64.getUrlDecoder().decode(parts[1]));
        mutation.accept(payload);
        String content = parts[0] + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(JSON.writeValueAsBytes(payload));
        Signature signer = Signature.getInstance("SHA256withRSA");
        signer.initSign(KEYS.getPrivate()); signer.update(content.getBytes(StandardCharsets.US_ASCII));
        return content + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(signer.sign());
    }
    @TestConfiguration(proxyBeanMethods = false)
    static class CaptureConfig {
        @Bean CapturedEvents capturedEvents() { return new CapturedEvents(); }
    }
    /** Captures only test-generated OTP/token events, not production traffic. */
    static class CapturedEvents {
        private final Map<String,String> values = new ConcurrentHashMap<>();
        @EventListener
        public void capture(PayloadApplicationEvent<?> event) {
            Object payload = event.getPayload();
            String name = payload.getClass().getSimpleName();
            if (!name.equals("EmailVerificationEvent") && !name.equals("PasswordResetEvent") && !name.equals("PhoneOtpEvent")) return;
            if (!payload.getClass().isRecord()) return;
            String recipient = null, secret = null;
            try {
                for (var component : payload.getClass().getRecordComponents()) {
                    Object value = component.getAccessor().invoke(payload);
                    if (!(value instanceof String text)) continue;
                    if (text.contains("@") || text.matches("\\+947[0-9]{8}")) recipient = text;
                    else if (text.matches("[A-Za-z0-9_-]{43}|[0-9]{6}")) secret = text;
                }
                if (recipient != null && secret != null) values.put(name + ":" + recipient, secret);
            } catch (ReflectiveOperationException e) { throw new IllegalStateException("Cannot capture test event", e); }
        }
        String take(String event, String recipient) {
            String value = values.remove(event + ":" + recipient);
            assertNotNull(value, "Expected test verification event was not captured: " + event);
            return value;
        }
    }
}
