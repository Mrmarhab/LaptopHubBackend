package com.laptophub.laptophub_backend.security.config;

import com.laptophub.laptophub_backend.constant.ApiConstants;
import com.laptophub.laptophub_backend.security.audit.SecurityAuditFilter;
import com.laptophub.laptophub_backend.security.audit.SecurityAuditService;
import com.laptophub.laptophub_backend.security.handler.RestAccessDeniedHandler;
import com.laptophub.laptophub_backend.security.handler.RestAuthenticationEntryPoint;
import com.laptophub.laptophub_backend.security.handler.SecurityErrorWriter;
import com.laptophub.laptophub_backend.security.ratelimit.RateLimitFilter;
import com.laptophub.laptophub_backend.security.ratelimit.RateLimitService;
import com.laptophub.laptophub_backend.security.service.CustomUserDetailsService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import tools.jackson.databind.ObjectMapper;

@Configuration(proxyBeanMethods = false)
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {
    private final boolean swaggerPublic;

    public SecurityConfig(@Value("${app.security.swagger-public:false}") boolean swaggerPublic) {
        this.swaggerPublic = swaggerPublic;
    }

    @Bean
    public SecurityErrorWriter securityErrorWriter(ObjectMapper objectMapper) {
        return new SecurityErrorWriter(objectMapper);
    }
    @Bean
    public RestAuthenticationEntryPoint restAuthenticationEntryPoint(SecurityErrorWriter writer) {
        return new RestAuthenticationEntryPoint(writer);
    }
    @Bean
    public RestAccessDeniedHandler restAccessDeniedHandler(SecurityErrorWriter writer) {
        return new RestAccessDeniedHandler(writer);
    }
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        var authoritiesConverter = new JwtGrantedAuthoritiesConverter();
        authoritiesConverter.setAuthoritiesClaimName("role");
        authoritiesConverter.setAuthorityPrefix("ROLE_");
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);
        return converter;
    }
    @Bean
    public DaoAuthenticationProvider authenticationProvider(CustomUserDetailsService userDetailsService,
                                                             PasswordEncoder passwordEncoder) {
        var provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        provider.setHideUserNotFoundExceptions(true);
        return provider;
    }
    @Bean
    public AuthenticationManager authenticationManager(DaoAuthenticationProvider provider) {
        var manager = new ProviderManager(provider);
        manager.setEraseCredentialsAfterAuthentication(true);
        return manager;
    }
    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtDecoder jwtDecoder,
            JwtAuthenticationConverter jwtAuthenticationConverter,
            RateLimitService rateLimitService,
            ObjectMapper objectMapper,
            Environment environment,
            RestAuthenticationEntryPoint authenticationEntryPoint,
            RestAccessDeniedHandler accessDeniedHandler,
            SecurityAuditService securityAuditService,
            @Value("${app.security.audit.filter-events-per-minute:120}") int auditFilterEventsPerMinute
    ) throws Exception {
        var rateLimitFilter = new RateLimitFilter(rateLimitService, objectMapper, environment);
        var securityAuditFilter = new SecurityAuditFilter(securityAuditService, auditFilterEventsPerMinute);

        http.cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .requestCache(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                // Register rate limiter first so its custom order is known.
                .addFilterBefore(rateLimitFilter, BearerTokenAuthenticationFilter.class)
                // Outer audit filter sees denials from both the limiter and JWT filters.
                .addFilterBefore(securityAuditFilter, RateLimitFilter.class)
                .oauth2ResourceServer(oauth2 -> oauth2
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                        .jwt(jwt -> jwt.decoder(jwtDecoder).jwtAuthenticationConverter(jwtAuthenticationConverter)))
                .headers(headers -> headers.frameOptions(frame -> frame.deny())
                        .contentTypeOptions(Customizer.withDefaults()))
                .exceptionHandling(exception -> exception.authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .authorizeHttpRequests(auth -> {
                    String api = ApiConstants.API_VERSION;
                    auth.requestMatchers(HttpMethod.GET, ApiConstants.HEALTH_PATH, "/actuator/health").permitAll();
                    auth.requestMatchers(HttpMethod.POST,
                            api + "/auth/register", api + "/auth/login", api + "/auth/refresh",
                            api + "/auth/email/verify", api + "/auth/password/forgot",
                            api + "/auth/password/reset").permitAll();
                    auth.requestMatchers(HttpMethod.POST,
                            ApiConstants.API_VERSION + "/users/me/change-password",
                            ApiConstants.API_VERSION + "/users/me/email/change-request",
                            ApiConstants.API_VERSION + "/users/me/email/confirm-change",
                            ApiConstants.API_VERSION + "/users/me/phone/change-request",
                            ApiConstants.API_VERSION + "/users/me/phone/confirm-change"
                    ).hasAnyRole("CUSTOMER", "ADMIN", "DELIVERY_STAFF");
                    auth.requestMatchers(HttpMethod.GET,
                            ApiConstants.API_VERSION + "/locations/provinces",
                            ApiConstants.API_VERSION + "/locations/districts",
                            ApiConstants.API_VERSION + "/locations/provinces/*/districts"
                    ).permitAll();
                    auth.requestMatchers(HttpMethod.POST,
                            api + "/auth/logout", api + "/auth/logout-all",
                            api + "/auth/email/request-verification", api + "/auth/phone/request-otp",
                            api + "/auth/phone/verify").authenticated();
                    auth.requestMatchers(
                            HttpMethod.GET,
                            api + "/users/me"
                    ).hasAnyRole(
                            "CUSTOMER",
                            "ADMIN",
                            "DELIVERY_STAFF"
                    );
                    auth.requestMatchers(HttpMethod.GET,
                            ApiConstants.API_VERSION + "/addresses",
                            ApiConstants.API_VERSION + "/addresses/*").hasRole("CUSTOMER");
                    // ========================================
// ADMINISTRATOR USER MANAGEMENT
// ========================================

                    auth.requestMatchers(
                            HttpMethod.GET,

                            ApiConstants.API_VERSION
                                    + "/admin/users",

                            ApiConstants.API_VERSION
                                    + "/admin/users/*"

                    ).hasRole("ADMIN");

                    auth.requestMatchers(
                            HttpMethod.POST,

                            ApiConstants.API_VERSION
                                    + "/admin/users/delivery-staff"

                    ).hasRole("ADMIN");

                    auth.requestMatchers(
                            HttpMethod.PATCH,

                            ApiConstants.API_VERSION
                                    + "/admin/users/*/enable",

                            ApiConstants.API_VERSION
                                    + "/admin/users/*/disable"

                    ).hasRole("ADMIN");
                    auth.requestMatchers(HttpMethod.POST,
                            ApiConstants.API_VERSION + "/addresses").hasRole("CUSTOMER");
                    auth.requestMatchers(HttpMethod.PUT,
                            ApiConstants.API_VERSION + "/addresses/*").hasRole("CUSTOMER");
                    auth.requestMatchers(HttpMethod.DELETE,
                            ApiConstants.API_VERSION + "/addresses/*").hasRole("CUSTOMER");
                    auth.requestMatchers(HttpMethod.PATCH,
                            ApiConstants.API_VERSION + "/addresses/*/default").hasRole("CUSTOMER");
                    auth.requestMatchers(
                            HttpMethod.PUT,
                            api + "/users/me/profile"
                    ).hasAnyRole(
                            "CUSTOMER",
                            "ADMIN",
                            "DELIVERY_STAFF"
                    );
                    auth.requestMatchers(HttpMethod.GET,
                            api + "/auth/email/status", api + "/auth/phone/status").authenticated();
                    if (swaggerPublic) {
                        auth.requestMatchers(HttpMethod.GET, "/swagger-ui.html", "/swagger-ui/**",
                                "/v3/api-docs", "/v3/api-docs/**").permitAll();
                    }
                    auth.anyRequest().denyAll();
                });
        return http.build();
    }
}
