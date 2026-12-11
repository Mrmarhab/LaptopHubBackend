package com.laptophub.laptophub_backend.security.ratelimit;

import com.laptophub.laptophub_backend.constant.ApiConstants;

import com.laptophub.laptophub_backend.dto.ErrorResponse;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.MDC;

import org.springframework.core.env.Environment;

import org.springframework.web.filter.OncePerRequestFilter;

import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.Duration;

public class RateLimitFilter
        extends OncePerRequestFilter {

    private final RateLimitService rateLimitService;

    private final ObjectMapper objectMapper;

    private final Environment environment;

    public RateLimitFilter(

            RateLimitService rateLimitService,

            ObjectMapper objectMapper,

            Environment environment

    ) {

        this.rateLimitService =
                rateLimitService;

        this.objectMapper =
                objectMapper;

        this.environment =
                environment;
    }

    // ================================================
    // FILTER EXCLUSIONS
    // ================================================

    @Override
    protected boolean shouldNotFilter(
            HttpServletRequest request
    ) {

        boolean enabled =
                environment.getProperty(
                        "app.security.rate-limit.enabled",
                        Boolean.class,
                        true
                );

        String path = requestPath(request);

        return !enabled

                || "OPTIONS".equals(request.getMethod())

                || !path.startsWith(
                ApiConstants.API_VERSION + "/"
        )

                || path.equals(
                ApiConstants.HEALTH_PATH
        );
    }

    // ================================================
    // PROCESS REQUEST
    // ================================================

    @Override
    protected void doFilterInternal(

            HttpServletRequest request,

            HttpServletResponse response,

            FilterChain filterChain

    ) throws ServletException, IOException {

        String path = requestPath(request);

        String method = request.getMethod();

        String ip = ClientIpResolver.resolve(request);

        // 1. General API request limit.

        RateLimitPolicy generalPolicy =
                new RateLimitPolicy(

                        getLimit("general-per-minute", 120),

                        Duration.ofMinutes(1)
                );

        RateLimitDecision generalDecision =
                rateLimitService.tryConsume(

                        "ip:general:" + ip,

                        generalPolicy
                );

        if (!generalDecision.allowed()) {

            reject(
                    request,
                    response,
                    generalDecision
            );

            return;
        }

        // 2. Endpoint-specific request limit.

        EndpointPolicy endpointPolicy =
                resolvePolicy(method, path);

        if (endpointPolicy != null) {

            RateLimitDecision endpointDecision =
                    rateLimitService.tryConsume(

                            "ip:" + endpointPolicy.name()
                                    + ":" + ip,

                            endpointPolicy.policy()
                    );

            if (!endpointDecision.allowed()) {

                reject(
                        request,
                        response,
                        endpointDecision
                );

                return;
            }
        }

        // 3. Continue to authentication and controller.

        filterChain.doFilter(
                request,
                response
        );
    }

    // ================================================
    // ENDPOINT POLICIES
    // ================================================

    private EndpointPolicy resolvePolicy(

            String method,

            String path

    ) {

        if (!"POST".equals(method)) {

            return null;
        }

        String authPath =
                ApiConstants.API_VERSION + "/auth";

        if (path.equals(authPath + "/login")) {

            return minutePolicy(
                    "login",
                    "login-per-minute",
                    20
            );
        }

        if (path.equals(authPath + "/register")) {

            return hourPolicy(
                    "registration",
                    "registration-per-hour",
                    5
            );
        }

        if (path.equals(authPath + "/refresh")) {

            return minutePolicy(
                    "refresh",
                    "refresh-per-minute",
                    30
            );
        }

        if (path.equals(authPath + "/password/forgot")) {

            return hourPolicy(
                    "forgot-password",
                    "forgot-password-per-hour",
                    10
            );
        }

        if (path.equals(authPath + "/password/reset")) {

            return minutePolicy(
                    "password-reset",
                    "password-reset-per-minute",
                    10
            );
        }

        if (path.equals(
                authPath + "/email/request-verification"
        )) {

            return hourPolicy(
                    "email-request",
                    "email-request-per-hour",
                    10
            );
        }

        if (path.equals(authPath + "/email/verify")) {

            return minutePolicy(
                    "email-verify",
                    "email-verify-per-minute",
                    20
            );
        }

        if (path.equals(authPath + "/phone/request-otp")) {

            return hourPolicy(
                    "phone-request",
                    "phone-request-per-hour",
                    10
            );
        }

        if (path.equals(authPath + "/phone/verify")) {

            return minutePolicy(
                    "phone-verify",
                    "phone-verify-per-minute",
                    20
            );
        }

        return null;
    }

    // ================================================
    // CONFIGURATION HELPERS
    // ================================================

    private int getLimit(

            String property,

            int defaultValue

    ) {

        return environment.getProperty(

                "app.security.rate-limit." + property,

                Integer.class,

                defaultValue
        );
    }

    private EndpointPolicy minutePolicy(

            String name,

            String property,

            int defaultLimit

    ) {

        return new EndpointPolicy(

                name,

                new RateLimitPolicy(

                        getLimit(property, defaultLimit),

                        Duration.ofMinutes(1)
                )
        );
    }

    private EndpointPolicy hourPolicy(

            String name,

            String property,

            int defaultLimit

    ) {

        return new EndpointPolicy(

                name,

                new RateLimitPolicy(

                        getLimit(property, defaultLimit),

                        Duration.ofHours(1)
                )
        );
    }

    // ================================================
    // REQUEST PATH
    // ================================================

    private String requestPath(
            HttpServletRequest request
    ) {

        String uri = request.getRequestURI();

        String contextPath = request.getContextPath();

        return uri.substring(
                contextPath.length()
        );
    }

    // ================================================
    // HTTP 429 RESPONSE
    // ================================================

    private void reject(

            HttpServletRequest request,

            HttpServletResponse response,

            RateLimitDecision decision

    ) throws IOException {

        response.setStatus(429);

        response.setContentType(
                "application/json"
        );

        response.setCharacterEncoding("UTF-8");

        response.setHeader(

                "Retry-After",

                Long.toString(
                        decision.retryAfterSeconds()
                )
        );

        response.setHeader(
                "Cache-Control",
                "no-store"
        );

        ErrorResponse error = ErrorResponse.of(

                429,

                "RATE_LIMIT_EXCEEDED",

                "Too many requests. Please try again later.",

                request.getRequestURI(),

                MDC.get("traceId")
        );

        objectMapper.writeValue(

                response.getOutputStream(),

                error
        );
    }

    private record EndpointPolicy(

            String name,

            RateLimitPolicy policy

    ) {
    }
}