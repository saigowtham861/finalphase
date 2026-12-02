package com.foodapp.user.security;

import com.foodapp.common.ApiException;
import com.foodapp.user.entity.Role;
import com.foodapp.user.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;

@Service
public class JwtService {
    public static final String ACCESS = "access";
    public static final String REFRESH = "refresh";

    private final SecretKey key;
    private final Duration accessTtl;
    private final Duration refreshTtl;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.access-ttl-minutes}") long accessMinutes,
                      @Value("${app.jwt.refresh-ttl-days}") long refreshDays) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessTtl = Duration.ofMinutes(accessMinutes);
        this.refreshTtl = Duration.ofDays(refreshDays);
    }

    public String generateAccessToken(User u) { return build(u, ACCESS, accessTtl); }

    public String generateRefreshToken(User u) { return build(u, REFRESH, refreshTtl); }

    public long accessTtlSeconds() { return accessTtl.toSeconds(); }

    private String build(User u, String type, Duration ttl) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(String.valueOf(u.getId()))
                .claim("role", u.getRole().name())
                .claim("type", type)
                .issuedAt(new Date(now))
                .expiration(new Date(now + ttl.toMillis()))
                .signWith(key)
                .compact();
    }

    /** Parses and validates a token of the expected type. */
    public AuthUser parse(String token, String expectedType) {
        Claims c;
        try {
            c = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
        } catch (JwtException | IllegalArgumentException e) {
            throw ApiException.unauthorized("Invalid or expired token");
        }
        if (!expectedType.equals(c.get("type", String.class))) {
            throw ApiException.unauthorized("Invalid token type");
        }
        return new AuthUser(Long.valueOf(c.getSubject()), Role.valueOf(c.get("role", String.class)));
    }
}
