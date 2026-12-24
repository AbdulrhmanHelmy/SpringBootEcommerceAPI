package com.helmy.ecommerce.auth;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.text.ParseException;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;

@Service
public class JwtService {
    private final byte[] key;
    private final long accessSeconds;
    private final String issuer;

    public JwtService(@Value("${ecommerce.security.jwt-secret}") String encodedSecret,
                   @Value("${ecommerce.security.access-seconds:900}") long accessSeconds,
                   @Value("${ecommerce.security.issuer:ecommerce-api}") String issuer) {
        byte[] secret = Base64.getDecoder().decode(encodedSecret);
        if (secret.length < 32 || accessSeconds < 60 || accessSeconds > 900 || issuer.isBlank()) {
            throw new IllegalArgumentException("Invalid JWT configuration");
        }
        this.key = secret;
        this.accessSeconds = accessSeconds;
        this.issuer = issuer;
    }

    public String generateToken(Long userId, Long sessionId) {
        Instant now = Instant.now();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(issuer)
                .audience("ecommerce-access")
                .subject(userId.toString())
                .jwtID(sessionId.toString())
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(accessSeconds)))
                .build();
        SignedJWT token = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        try {
            token.sign(new MACSigner(key));
            return token.serialize();
        } catch (JOSEException exception) {
            throw new IllegalStateException("Unable to sign access token", exception);
        }
    }

    public JWTClaimsSet parse(String token) {
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            if (!JWSAlgorithm.HS256.equals(jwt.getHeader().getAlgorithm())
                    || !jwt.getHeader().isBase64URLEncodePayload()
                    || jwt.getHeader().getCustomParam("zip") != null
                    || !jwt.verify(new MACVerifier(key))) {
                throw new IllegalArgumentException("Invalid access token");
            }
            JWTClaimsSet claims = jwt.getJWTClaimsSet();
            Date now = new Date();
            if (!issuer.equals(claims.getIssuer()) || !claims.getAudience().contains("ecommerce-access")
                    || claims.getExpirationTime() == null || !claims.getExpirationTime().after(now)
                    || claims.getNotBeforeTime() != null && claims.getNotBeforeTime().after(now)
                    || claims.getIssueTime() == null || claims.getSubject() == null || claims.getJWTID() == null) {
                throw new IllegalArgumentException("Invalid access token");
            }
            return claims;
        } catch (ParseException | JOSEException exception) {
            throw new IllegalArgumentException("Invalid access token", exception);
        }
    }

    public long accessSeconds() {
        return accessSeconds;
    }
}
