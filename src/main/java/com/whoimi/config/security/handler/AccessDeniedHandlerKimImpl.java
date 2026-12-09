package com.whoimi.config.security.handler;

import com.whoimi.common.ResultInfo;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * @author whoimi
 * @since 2023-10-12
 **/
@Component
public class AccessDeniedHandlerKimImpl implements AccessDeniedHandler {
    private static final Logger log = LoggerFactory.getLogger(AccessDeniedHandlerKimImpl.class);

    @Resource
    private JsonMapper jsonMapper;

    @Override
    public void handle(HttpServletRequest request,
                       HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {
        log.debug("access denied", accessDeniedException);

        HttpStatus status = HttpStatus.FORBIDDEN;
        String body = jsonMapper.writeValueAsString(ResultInfo.fail(status.value(), "AccessDeniedException"));
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);

        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentLength(bytes.length);
        response.getOutputStream().write(bytes);
    }
}
