package com.whoimi.config.security;

import com.whoimi.config.security.handler.AccessDeniedHandlerKimImpl;
import com.whoimi.config.security.handler.AuthenticationFailureHandlerKimImpl;
import com.whoimi.config.security.handler.AuthenticationSuccessHandlerKimImpl;
import jakarta.annotation.Resource;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * WebMvcSecurityConfig
 *
 * @author whoimi
 * @since 2023-10-12
 **/
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class WebMvcSecurityConfig {
    @Resource
    private AuthenticationConverterKimImpl authenticationConverter;

    @Resource
    private AuthorizationManagerKimImpl authorizationManager;

    @Resource
    private AuthenticationManagerKimImpl authenticationManager;

    @Resource
    private AuthenticationSuccessHandlerKimImpl authenticationSuccessHandler;

    @Resource
    private SecurityContextRepositoryKimImpl securityContextRepository;

    @Resource
    private AuthenticationFailureHandlerKimImpl authenticationFailureHandler;

    @Resource
    private AccessDeniedHandlerKimImpl accessDeniedHandler;

    @Resource
    private ApplicationContext applicationContext;

    @Bean
    public SecurityFilterChain appFilterChain(HttpSecurity http) throws Exception {
        Set<String> anonymousUrls = getAnonymousUrls();

        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .securityContext(context -> context.securityContextRepository(securityContextRepository))
                .authorizeHttpRequests(authorize -> {
                    if (!anonymousUrls.isEmpty()) {
                        authorize.requestMatchers(anonymousUrls.toArray(String[]::new)).permitAll();
                    }
                    authorize.requestMatchers(HttpMethod.POST, "/auth/login").permitAll();
                    authorize.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll();
                    authorize.requestMatchers("/web/**").authenticated();
                    authorize.anyRequest().access(authorizationManager);
                })
                .exceptionHandling(exception -> exception.accessDeniedHandler(accessDeniedHandler))
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(Customizer.withDefaults())
                .addFilterAt(usernamePasswordAuthenticationFilter(), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public UsernamePasswordAuthenticationFilter usernamePasswordAuthenticationFilter() {
        UsernamePasswordAuthenticationFilter filter = new UsernamePasswordAuthenticationFilter(authenticationManager);
        filter.setRequiresAuthenticationRequestMatcher(PathPatternRequestMatcher.pathPattern(HttpMethod.POST, "/auth/login"));
        filter.setAuthenticationConverter(authenticationConverter);
        filter.setAuthenticationSuccessHandler(authenticationSuccessHandler);
        filter.setAuthenticationFailureHandler(authenticationFailureHandler);
        filter.setSecurityContextRepository(securityContextRepository);
        return filter;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(List.of("*"));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    private Set<String> getAnonymousUrls() {
        RequestMappingHandlerMapping mapping =
                applicationContext.getBean("requestMappingHandlerMapping", RequestMappingHandlerMapping.class);
        Map<RequestMappingInfo, HandlerMethod> handlerMethodMap = mapping.getHandlerMethods();
        Set<String> anonymousUrls = new HashSet<>();

        for (Map.Entry<RequestMappingInfo, HandlerMethod> entry : handlerMethodMap.entrySet()) {
            HandlerMethod handlerMethod = entry.getValue();
            AnonymousKimAccess anonymous = handlerMethod.getMethodAnnotation(AnonymousKimAccess.class);
            if (anonymous == null) {
                continue;
            }
            Set<String> paths = entry.getKey().getPatternValues();
            anonymousUrls.addAll(paths);
            anonymousUrls.addAll(paths.stream()
                    .map(path -> "/gateway-api" + path)
                    .collect(Collectors.toSet()));
        }
        return anonymousUrls;
    }
}
