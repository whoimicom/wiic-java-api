package com.whoimi.config.security;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.context.HttpRequestResponseHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * 从 token 中提取用户凭证
 *
 * @author whoimi
 * @since 2023-10-12
 **/
@Component
public class SecurityContextRepositoryKimImpl implements SecurityContextRepository {
    private static final Logger log = LoggerFactory.getLogger(SecurityContextRepositoryKimImpl.class);

    @Resource
    private AuthenticationManagerKimImpl authenticationManager;

    @Resource
    private JwtTokenUtil jwtTokenUtil;

    @Override
    public boolean containsContext(HttpServletRequest request) {
        return hasBearerToken(request);
    }

    @Override
    @SuppressWarnings("deprecation")
    public SecurityContext loadContext(HttpRequestResponseHolder holder) {
        HttpServletRequest request = holder.getRequest();
        SecurityContext context = new SecurityContextImpl();

        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (!hasBearerToken(request)) {
            holder.setRequest(new SecurityRequestWrapper(request, null, null, null));
            return context;
        }

        String token = authorization.substring(JwtTokenUtil.AUTH_BEARER.length());
        if (token.isEmpty()) {
            holder.setRequest(new SecurityRequestWrapper(request, null, null, null));
            return context;
        }

        String username = jwtTokenUtil.getUsernameFromToken(token);
        jwtTokenUtil.validateToken(token, username);
        String userId = jwtTokenUtil.getIdFromToken(token);
        List<GrantedAuthority> authorities = jwtTokenUtil.getAuthentication(token);
        log.debug("token: {}", token);

        UsernamePasswordAuthenticationToken authRequest =
                new UsernamePasswordAuthenticationToken(username, null, authorities);
        Authentication authentication = authenticationManager.authenticate(authRequest);
        context.setAuthentication(authentication);

        holder.setRequest(new SecurityRequestWrapper(request, userId, username, authorization));
        return context;
    }

    @Override
    public void saveContext(SecurityContext context, HttpServletRequest request, HttpServletResponse response) {
    }

    private boolean hasBearerToken(HttpServletRequest request) {
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        return authorization != null
                && !authorization.isEmpty()
                && authorization.startsWith(JwtTokenUtil.AUTH_BEARER);
    }

    private static final class SecurityRequestWrapper extends HttpServletRequestWrapper {
        private final Map<String, String> securityHeaders = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        private SecurityRequestWrapper(HttpServletRequest request, String userId, String username, String authorization) {
            super(request);
            if (userId != null) {
                securityHeaders.put(JwtTokenUtil.AUTH_USER_ID, userId);
            }
            if (username != null) {
                securityHeaders.put(JwtTokenUtil.AUTH_USERNAME, username);
            }
            if (authorization != null) {
                securityHeaders.put(JwtTokenUtil.AUTH_AUTHORITIES, authorization);
            }
        }

        @Override
        public String getHeader(String name) {
            if (HttpHeaders.AUTHORIZATION.equalsIgnoreCase(name)) {
                return null;
            }
            String value = securityHeaders.get(name);
            return value == null ? super.getHeader(name) : value;
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            if (HttpHeaders.AUTHORIZATION.equalsIgnoreCase(name)) {
                return Collections.emptyEnumeration();
            }
            if (securityHeaders.containsKey(name)) {
                return Collections.enumeration(List.of(securityHeaders.get(name)));
            }
            return super.getHeaders(name);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            Set<String> names = new LinkedHashSet<>(Collections.list(super.getHeaderNames()));
            names.removeIf(HttpHeaders.AUTHORIZATION::equalsIgnoreCase);
            names.addAll(securityHeaders.keySet());
            return Collections.enumeration(names);
        }
    }
}
