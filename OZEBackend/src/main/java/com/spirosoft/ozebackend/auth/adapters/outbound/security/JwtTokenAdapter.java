package com.spirosoft.ozebackend.auth.adapters.outbound.security;

import com.spirosoft.ozebackend.auth.application.port.outbound.AuthTokens;
import com.spirosoft.ozebackend.auth.domain.model.Account;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Optional;

@Component
public class JwtTokenAdapter implements AuthTokens {
    private static final String ISSUER = "OZEBackend";
    private static final Duration TOKEN_LIFETIME = Duration.ofHours(1);

    private final SecretKey key;
    private final JwtParser parser;

    public JwtTokenAdapter(@Value("${JWT_SECRET:}") String secret) {
        this.key = signingKey(secret);
        this.parser = Jwts.parser()
                .verifyWith(key)
                .requireIssuer(ISSUER)
                .build();
    }

    @Override
    public String issue(String email) {
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer(ISSUER)
                .subject(email)
                .claim("roles", List.of(Account.ROLE))
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(TOKEN_LIFETIME)))
                .signWith(key, Jwts.SIG.HS512)
                .compact();
    }

    @Override
    public Optional<String> verify(String token) {
        try {
            var signed = parser.parseSignedClaims(token);
            var claims = signed.getPayload();
            String subject = claims.getSubject();
            if (!Jwts.SIG.HS512.getId().equals(signed.getHeader().getAlgorithm())
                    || subject == null || subject.isBlank() || claims.getExpiration() == null) {
                return Optional.empty();
            }
            return Optional.of(subject);
        } catch (JwtException | IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    private SecretKey signingKey(String secret) {
        if (secret.isBlank()) {
            return Jwts.SIG.HS512.key().build();
        }
        byte[] keyBytes = Base64.getDecoder().decode(secret.strip());
        if (keyBytes.length < 64) {
            throw new IllegalArgumentException("JWT_SECRET must be Base64 for at least 64 random bytes");
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
