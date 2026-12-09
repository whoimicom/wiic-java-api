package com.whoimi.config.security;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationConverter;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;

/**
 * @author whoimi
 * @since 2023-10-12
 **/
@Component
public class AuthenticationConverterKimImpl implements AuthenticationConverter {
    private static final Logger log = LoggerFactory.getLogger(AuthenticationConverterKimImpl.class);
    private final JsonMapper jsonMapper;

    public AuthenticationConverterKimImpl(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @Override
    public Authentication convert(HttpServletRequest request) {
        try {
            Map<String, String> map = jsonMapper.readValue(request.getInputStream(), new TypeReference<>() {
            });
            String accessChannel = Optional.ofNullable(map.get("accessChannel")).orElse("UNKNOWN_CHANNEL");
            String loginType = Optional.ofNullable(map.get("loginType")).orElse("UNKNOWN_LOGIN_TYPE");
            String username = map.get("username");
            String password = map.get("password");

            UserDetailsKimImpl userDetails = new UserDetailsKimImpl(username, password);
            userDetails.setAccessChannel(accessChannel);
            userDetails.setLoginType(loginType);

            UsernamePasswordAuthenticationToken token = new UsernamePasswordAuthenticationToken(username, password);
            token.setDetails(userDetails);
            log.info(token.toString());
            return token;
        } catch (IOException e) {
            throw new AuthenticationServiceException("Failed to parse authentication request body", e);
        }
    }
}
