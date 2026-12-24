package com.helmy.ecommerce.auth;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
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
        assertThat(claims.getJWTID()).isEqualTo("12");
        assertThat(claims.getExpirationTime().getTime() - claims.getIssueTime().getTime()).isEqualTo(900_000);
    }

    @Test
    void rejectsRotatedKeyAndMalformedToken() {
        JwtService replacement = new JwtService(Base64.getEncoder().encodeToString(randomKey()), 900, "test-issuer");
        assertThatThrownBy(() -> replacement.parse(jwt.generateToken(7L, 12L))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> jwt.parse("malformed")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsExpiredTokenAndMissingAudience() throws Exception {
        Instant now = Instant.now();
        String expired = signedToken(now.minusSeconds(300), "ecommerce-access", null);
        String wrongAudience = signedToken(now.plusSeconds(300), null, null);
        assertThatThrownBy(() -> jwt.parse(expired)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> jwt.parse(wrongAudience)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsWeakKeyAndLongLifetime() {
        assertThatThrownBy(() -> new JwtService(Base64.getEncoder().encodeToString(new byte[16]), 900, "test"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new JwtService(Base64.getEncoder().encodeToString(key), 3600, "test"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsEncryptedAndCompressedInput() throws Exception {
        String compressed = signedToken(Instant.now().plusSeconds(300), "ecommerce-access", "DEF");
        assertThatIllegalArgumentException().isThrownBy(() -> jwt.parse(compressed));
        assertThatIllegalArgumentException().isThrownBy(() -> jwt.parse("a.b.c.d.e"));
    }

    private String signedToken(Instant expiration, String audience, String compression) throws Exception {
        var header = new JWSHeader.Builder(JWSAlgorithm.HS256);
        if (compression != null) {
            header.customParam("zip", compression);
        }
        var claims = new JWTClaimsSet.Builder().issuer("test-issuer").audience(audience)
                .subject("7").jwtID("12").issueTime(Date.from(Instant.now().minusSeconds(600)))
                .expirationTime(Date.from(expiration)).build();
        SignedJWT token = new SignedJWT(header.build(), claims);
        token.sign(new MACSigner(key));
        return token.serialize();
    }

    private static byte[] randomKey() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return bytes;
    }
}
