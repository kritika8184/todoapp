package com.todo.application.auth;

import com.todo.application.config.JwtProperties;
import com.todo.application.domain.Role;
import com.todo.application.security.UserPrincipal;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private final JwtProperties properties;

    public JwtService(JwtProperties properties) {
        this.properties = properties;
    }

    public String generateAccessToken(UserPrincipal principal) {
        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(properties.accessExpirationMinutes() * 60);
        return Jwts.builder()
                .subject(principal.getId().toString())
                .claim("orgId", principal.getOrganizationId().toString())
                .claim("role", principal.getRole().name())
                .claim("email", principal.getUsername())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(accessKey())
                .compact();
    }

    public String generateRefreshTokenValue() {
        return UUID.randomUUID().toString() + "." + UUID.randomUUID();
    }

    public Claims parseAccessToken(String token) {
        return Jwts.parser()
                .verifyWith(accessKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public UUID extractUserId(String accessToken) {
        return UUID.fromString(parseAccessToken(accessToken).getSubject());
    }

    public long accessExpirationSeconds() {
        return properties.accessExpirationMinutes() * 60;
    }

    public long refreshExpirationDays() {
        return properties.refreshExpirationDays();
    }

    private SecretKey accessKey() {
        return Keys.hmacShaKeyFor(properties.accessSecret().getBytes(StandardCharsets.UTF_8));
    }
}
