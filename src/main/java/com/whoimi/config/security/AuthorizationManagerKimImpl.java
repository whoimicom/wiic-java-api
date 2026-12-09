package com.whoimi.config.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationResult;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

/**
 * 授权逻辑处理中心
 *
 * @author whoimi
 * @since 2023-10-12
 **/
@Component
public class AuthorizationManagerKimImpl implements AuthorizationManager<RequestAuthorizationContext> {
    private static final Logger log = LoggerFactory.getLogger(AuthorizationManagerKimImpl.class);

    @Override
    public AuthorizationResult authorize(Supplier<? extends Authentication> authentication, RequestAuthorizationContext context) {
        Authentication auth = authentication.get();
        String path = context.getRequest().getRequestURI();
        log.info(path);

        boolean granted = auth != null
                && auth.isAuthenticated()
                && auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(path::equals);

        return new AuthorizationDecision(granted);
    }
}
