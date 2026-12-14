package com.uni.user.security;

import com.uni.user.repository.UserRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Optional;

@Component
public class JwtService {
    private final SecretKey key;
    private final UserRepository users;
    private final long expirationMinutes;

    public JwtService(@Value("${jwt.secret}") String secret,
                      @Value("${jwt.expiration-minutes}") long expirationMinutes, UserRepository users) {
        this.users = users;
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMinutes = expirationMinutes;
    }

    public String createToken(Long userId, String email, String role, String name, long sessionVersion) {
        return build(userId, email, role, name, expirationMinutes, sessionVersion);
    }

    public String createServiceToken() {
        return build(0L, "internaluser-service", "SERVICE", null, 5, 0);
    }

    private String build(Long userId, String email, String role, String name, long minutes, long sessionVersion) {
        Date now = new Date();
        return Jwts.builder()
                .subject(email)
                .claim("userId", userId)
                .claim("role", role)
                .claim("name", name)
                .claim("sessionVersion", sessionVersion)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + minutes * 60_000))
                .signWith(key)
                .compact();
    }

    public Optional<AuthUser> parse(String token) {
        try {
            Claims c = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            Number id = c.get("userId", Number.class);
            String role = c.get("role", String.class);
            if (id == null || role == null) return Optional.empty();
            if (!"SERVICE".equals(role)) {
                Number version = c.get("sessionVersion", Number.class);
                long expected = version == null ? 0 : version.longValue();
                if (!users.existsByIdAndActiveTrueAndSessionVersion(id.longValue(), expected)) return Optional.empty();
            }
            return Optional.of(new AuthUser(id.longValue(), c.getSubject(), role));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
