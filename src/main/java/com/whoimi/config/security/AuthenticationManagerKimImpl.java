package com.whoimi.config.security;

import jakarta.annotation.Resource;
import org.springframework.context.annotation.Primary;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * @author whoimi
 * @since 2023-10-12
 **/
@Component
@Primary
public class AuthenticationManagerKimImpl implements AuthenticationManager {
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Resource
    private UserDetailsServiceKimImpl userDetailsService;

    @Override
    public Authentication authenticate(Authentication authentication) {
        if (authentication.isAuthenticated()) {
            return authentication;
        }

        String username = authentication.getName();
        UserDetails userDetails = userDetailsService.loadUserByUsername(username);
        String password = userDetails.getPassword();
        if (!passwordEncoder.matches(authentication.getCredentials().toString(), password)) {
            throw new BadCredentialsException("用户不存在或者密码错误");
        }

        UsernamePasswordAuthenticationToken token =
                new UsernamePasswordAuthenticationToken(username, password, userDetails.getAuthorities());
        token.setDetails(authentication.getDetails());
        SecurityContextHolder.getContext().setAuthentication(token);
        return token;
    }

    public static void main(String[] args) {
        BCryptPasswordEncoder bCryptPasswordEncoder = new BCryptPasswordEncoder();
        System.out.println(bCryptPasswordEncoder.encode("123456"));
    }
}
