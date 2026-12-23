package com.helmy.ecommerce.auth;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;

import static org.assertj.core.api.Assertions.*;

class JWTUtilTest {
    private final byte[] key = randomKey();
    private final JwtService jwt = new JwtService(Base64.getEncoder().encodeToString(key), 900, "test-issuer");

    @Test
    void signedTokenContainsUserSessionAndShortLifetime() {
        var claims = jwt.parse(jwt.generateToken(7L, 12L));
        assertThat(claims.getSubject()).isEqualTo("7");
        assertThat(claims.getId()).isEqualTo("12");
        assertThat(claims.getExpiration().getTime() - claims.getIssuedAt().getTime()).isEqualTo(900_000);
    }

    @Test
    void rejectsRotatedKeyAndMalformedToken() {
        JwtService replacement = new JwtService(Base64.getEncoder().encodeToString(randomKey()), 900, "test-issuer");
        assertThatThrownBy(() -> replacement.parse(jwt.generateToken(7L, 12L))).isInstanceOf(JwtException.class);
        assertThatThrownBy(() -> jwt.parse("malformed")).isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsExpiredTokenAndMissingAudience() {
        Instant now = Instant.now();
        String expired = Jwts.builder().issuer("test-issuer").audience().add("ecommerce-access").and()
                .subject("7").id("12").issuedAt(Date.from(now.minusSeconds(1200)))
                .expiration(Date.from(now.minusSeconds(300)))
                .signWith(Keys.hmacShaKeyFor(key), Jwts.SIG.HS256).compact();
        String wrongAudience = Jwts.builder().issuer("test-issuer").subject("7").id("12")
                .issuedAt(Date.from(now)).expiration(Date.from(now.plusSeconds(300)))
                .signWith(Keys.hmacShaKeyFor(key), Jwts.SIG.HS256).compact();
        assertThatThrownBy(() -> jwt.parse(expired)).isInstanceOf(JwtException.class);
        assertThatThrownBy(() -> jwt.parse(wrongAudience)).isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsWeakKeyAndLongLifetime() {
        assertThatThrownBy(() -> new JwtService(Base64.getEncoder().encodeToString(new byte[16]), 900, "test"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new JwtService(Base64.getEncoder().encodeToString(key), 3600, "test"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static byte[] randomKey() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return bytes;
    }
}
