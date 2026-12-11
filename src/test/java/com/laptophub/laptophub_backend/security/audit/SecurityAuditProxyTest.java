package com.laptophub.laptophub_backend.security.audit;

import com.laptophub.laptophub_backend.auth.dto.request.LoginRequest;
import com.laptophub.laptophub_backend.auth.repository.UserAccountRepository;
import com.laptophub.laptophub_backend.auth.service.LoginService;
import com.laptophub.laptophub_backend.auth.service.RefreshTokenService;
import com.laptophub.laptophub_backend.exception.UnauthorizedException;
import com.laptophub.laptophub_backend.security.jwt.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SecurityAuditProxyTest {
    @Test void realLoginMethodIsInterceptedByPointcut() {
        var manager = mock(AuthenticationManager.class);
        when(manager.authenticate(any())).thenThrow(new BadCredentialsException("Invalid credentials"));
        var target = new LoginService(manager, mock(UserAccountRepository.class),
                mock(JwtService.class), mock(RefreshTokenService.class));
        var audit = mock(SecurityAuditService.class);
        var factory = new AspectJProxyFactory(target);
        factory.setProxyTargetClass(true);
        factory.addAspect(new SecurityAuditAspect(audit));
        LoginService proxy = factory.getProxy();
        assertThrows(UnauthorizedException.class, () -> proxy.login(new LoginRequest("customer@example.com", "WrongPassword12345")));
        verify(audit).record(SecurityEventType.LOGIN_FAILURE,null,SecurityAuditReason.INVALID_CREDENTIALS);
    }
}
