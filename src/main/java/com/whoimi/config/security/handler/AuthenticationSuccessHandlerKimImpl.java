package com.whoimi.config.security.handler;

import com.whoimi.common.ResultInfo;
import com.whoimi.config.security.JwtTokenUtil;
import com.whoimi.config.security.UserDetailsKimImpl;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * @author whoimi
 * @since 2023-10-12
 **/
@Component
public class AuthenticationSuccessHandlerKimImpl implements AuthenticationSuccessHandler {
    private static final Logger log = LoggerFactory.getLogger(AuthenticationSuccessHandlerKimImpl.class);

    @Resource
    private JwtTokenUtil jwtTokenUtil;

    @Resource
    private JsonMapper jsonMapper;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        UserDetailsKimImpl userDetails = (UserDetailsKimImpl) authentication.getDetails();
        String username = userDetails.getUsername();

        String bearer = jwtTokenUtil.generateToken(username, username, userDetails.getAuthorities());
        userDetails.eraseCredentials();
        userDetails.setBearer(bearer);

        byte[] bytes = jsonMapper.writeValueAsBytes(ResultInfo.ok(userDetails));
        response.setStatus(HttpStatus.OK.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentLength(bytes.length);
        response.getOutputStream().write(bytes);
        log.debug("authentication success: {}", username);
    }
}
