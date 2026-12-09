package com.whoimi.config.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;

import javax.crypto.SecretKey;
import java.io.Serializable;
import java.util.*;
import java.util.function.Function;

/**
 *
 */
@Component
public class JwtTokenUtil implements Serializable {
    private static final Logger log = LoggerFactory.getLogger(JwtTokenUtil.class);

    public static final String AUTH_BEARER = "Bearer ";
    public static final String AUTH_USER_ID = "AUTH_USER_ID";
    public static final String AUTH_USERNAME = "AUTH_USERNAME";
    public static final String AUTH_AUTHORITIES = "AUTH_AUTHORITIES";
    private final SecretKey key;
    private final long expiration;

    public JwtTokenUtil(@Value("${jwt.base64EncodedSecretKey}") String base64EncodedSecretKey,
                        @Value("${jwt.expiration}") long expiration) {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(base64EncodedSecretKey));
        this.expiration = expiration;
    }


    /**
     * while creating the token -
     * 1. Define  claims of the token, like Issuer, Expiration, Subject, and the ID
     * 2. Sign the JWT using the HS512 algorithm and secret key.
     * 3. According to JWS Compact Serialization(<a href="https://tools.ietf.org/html/draft-ietf-jose-json-web-signature-41#section-3.1">...</a>)
     * compaction of the JWT to a URL-safe string
     *
     * @param username    username
     * @param authorities authorities
     * @return token
     */
    public String generateToken(String id, String username, Collection<? extends GrantedAuthority> authorities) {
        Set<String> authorityListToSet = AuthorityUtils.authorityListToSet(authorities);
        return Jwts.builder()
                .claim(AUTH_AUTHORITIES, authorityListToSet)
                .id(id)
                .subject(username)
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + expiration * 1000))
                .signWith(key, Jwts.SIG.HS512)
                .compact();
    }

    /**
     * retrieve username from jwt token
     *
     * @param token token
     * @return getUsernameFromToken
     */
    public String getUsernameFromToken(String token) {
        return getClaimsFromToken(token, Claims::getSubject);
    }

    /**
     * @param token token
     * @return userid
     */
    public String getIdFromToken(String token) {
        return getClaimsFromToken(token, Claims::getId);
    }

    /**
     * retrieve expiration date from jwt token
     *
     * @param token token
     * @return getExpirationDateFromToken
     */
    public Date getExpirationDateFromToken(String token) {
        return getClaimsFromToken(token, Claims::getExpiration);
    }

    private <T> T getClaimsFromToken(String token, Function<Claims, T> claimsResolver) {
        Claims claims = parseClaims(token);
        Object authorities = claims.get(AUTH_AUTHORITIES);

        String id = claims.getId();
        String subject = claims.getSubject();
        String issuer = claims.getIssuer();
        Date expiration = claims.getExpiration();
        Date notBefore = claims.getNotBefore();
        String audience = claims.getAudience().toString();
        Date issuedAt = claims.getIssuedAt();
        log.debug(" authorities:{},id:{} Subject:{} Issuer:{} Expiration:{} getNotBefore:{} getAudience:{} getIssuedAt:{} "
                , authorities, id, subject, issuer, expiration, notBefore, audience, issuedAt);
        return claimsResolver.apply(claims);
    }

    public Claims getClaimsFromToken(String token) {
        return parseClaims(token);
    }

    /**
     * getAuthentication
     *
     * @param token token
     * @return List<GrantedAuthority>
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public List<GrantedAuthority> getAuthentication(String token) {
        List<GrantedAuthority> authorities = new ArrayList<>(10);
        ArrayList value = (ArrayList) getTokenBody(token).get(AUTH_AUTHORITIES);
        value.forEach(rule -> authorities.add(new SimpleGrantedAuthority(rule.toString())));
        return authorities;
    }

    private Claims getTokenBody(String token) {
        return parseClaims(token);
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * validate token
     *
     * @param token    token
     * @param username username
     * @return result
     */
    public Boolean validateToken(String token, String username) {
        Claims claims = parseClaims(token);
        return username.equals(claims.getSubject()) && claims.getExpiration().after(new Date());
    }

    public List<GrantedAuthority> genAuthorities(Collection<? extends GrantedAuthority> authorities) {
        Assert.notNull(authorities, "userAuthorities cannot be null");
        List<GrantedAuthority> list = new ArrayList<>(authorities.size());
        for (GrantedAuthority authority : authorities) {
            list.add(new SimpleGrantedAuthority(authority.getAuthority()));
        }
        return list;
    }
}
