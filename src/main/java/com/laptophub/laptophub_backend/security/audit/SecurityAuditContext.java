package com.laptophub.laptophub_backend.security.audit;

import com.laptophub.laptophub_backend.constant.ApiConstants;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.MDC;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.UUID;

/** Safe metadata only. Never reads authorization or forwarded-IP headers. */
public record SecurityAuditContext(String ipAddress, String traceId) {

    public SecurityAuditContext {
        ipAddress = safeIp(ipAddress);
        UUID trace = parseUuid(traceId);
        traceId = trace == null ? null : trace.toString();
    }

    public static SecurityAuditContext capture(
            HttpServletRequest request, boolean storeIp) {
        HttpServletRequest source = request;
        if (source == null && RequestContextHolder.getRequestAttributes()
                instanceof ServletRequestAttributes attributes) {
            source = attributes.getRequest();
        }
        return new SecurityAuditContext(
                storeIp && source != null ? source.getRemoteAddr() : null,
                MDC.get(ApiConstants.TRACE_ID_KEY));
    }

    public static UUID authenticatedAccountId() {
        Authentication authentication = SecurityContextHolder.getContext()
                .getAuthentication();
        if (authentication instanceof JwtAuthenticationToken jwt
                && jwt.isAuthenticated()) {
            return parseUuid(jwt.getToken().getSubject());
        }
        return null;
    }

    private static String safeIp(String value) {
        // The servlet container provides the actual address. Restrict length
        // and characters, and omit scoped or otherwise unusual values.
        return value != null && value.matches("[0-9A-Fa-f:.]{1,45}")
                ? value : null;
    }

    private static UUID parseUuid(String value) {
        if (value == null || value.length() != 36) {
            return null;
        }
        try {
            UUID uuid = UUID.fromString(value);
            return uuid.toString().equalsIgnoreCase(value) ? uuid : null;
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
