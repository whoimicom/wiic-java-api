package com.whoimi.config.security.handler;

import com.whoimi.common.ResultInfo;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.*;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * @author whoimi
 * @since 2023-10-12
 **/
@Component
public class AuthenticationFailureHandlerKimImpl implements AuthenticationFailureHandler {
    private static final Logger log = LoggerFactory.getLogger(AuthenticationFailureHandlerKimImpl.class);

    @Resource
    private JsonMapper jsonMapper;

    @Override
    public void onAuthenticationFailure(HttpServletRequest request,
                                        HttpServletResponse response,
                                        AuthenticationException exception) throws IOException {
        log.debug("authentication failure", exception);

        ResultInfo<String> resultInfo = ResultInfo.fail(HttpStatus.UNAUTHORIZED.value(), "onAuthenticationFailure");
        if (exception instanceof UsernameNotFoundException) {
            resultInfo.setResultMsg("UsernameNotFoundException");
        } else if (exception instanceof BadCredentialsException) {
            resultInfo.setResultMsg("BadCredentialsException");
        } else if (exception instanceof AccountExpiredException) {
            resultInfo.setResultMsg("AccountExpiredException");
        } else if (exception instanceof LockedException) {
            resultInfo.setResultMsg("LockedException");
        } else if (exception instanceof CredentialsExpiredException) {
            resultInfo.setResultMsg("CredentialsExpiredException");
        } else if (exception instanceof DisabledException) {
            resultInfo.setResultMsg("DisabledException");
        } else if (exception instanceof AuthenticationServiceException) {
            resultInfo.setResultMsg("AuthenticationServiceException");
        }

        byte[] bytes = jsonMapper.writeValueAsBytes(resultInfo);
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentLength(bytes.length);
        response.getOutputStream().write(bytes);
    }
}
