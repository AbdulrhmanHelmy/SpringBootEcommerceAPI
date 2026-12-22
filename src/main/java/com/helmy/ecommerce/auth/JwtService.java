package com.helmy.ecommerce.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;

@Service
public class JwtService {
    private final SecretKey key;
    private final long accessSeconds;
    private final String issuer;

    public JwtService(@Value("${ecommerce.security.jwt-secret}") String encodedSecret,
                   @Value("${ecommerce.security.access-seconds:900}") long accessSeconds,
                   @Value("${ecommerce.security.issuer:ecommerce-api}") String issuer) {
        byte[] secret = Base64.getDecoder().decode(encodedSecret);
        if (secret.length < 32 || accessSeconds < 60 || accessSeconds > 900 || issuer.isBlank()) {
            throw new IllegalArgumentException("Invalid JWT configuration");
        }
        this.key = Keys.hmacShaKeyFor(secret);
        this.accessSeconds = accessSeconds;
        this.issuer = issuer;
    }

    public String generateToken(Long userId, Long sessionId) {
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer(issuer)
                .audience().add("ecommerce-access").and()
                .subject(userId.toString())
                .id(sessionId.toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(accessSeconds)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    public Claims parse(String token) {
        Jws<Claims> jwt = Jwts.parser()
                .verifyWith(key)
                .requireIssuer(issuer)
                .requireAudience("ecommerce-access")
                .build()
                .parseSignedClaims(token);
        Claims claims = jwt.getPayload();
        if (!Jwts.SIG.HS256.getId().equals(jwt.getHeader().getAlgorithm())
                || claims.getExpiration() == null || claims.getIssuedAt() == null
                || claims.getSubject() == null || claims.getId() == null) {
            throw new IllegalArgumentException("Invalid access token");
        }
        return claims;
    }

    public long accessSeconds() {
        return accessSeconds;
    }
}
