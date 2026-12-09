package com.example.christmas.security;

import com.example.christmas.user.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import javax.crypto.SecretKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);
    private static final int MIN_KEY_BYTES = 32;
    /** One instance is enough and keeps the seeded state; constructing per call is wasteful. */
    private static final SecureRandom RANDOM = new SecureRandom();

    private final SecretKey key;
    private final Duration ttl;

    public JwtService(@Value("${app.jwt.secret:}") String secret,
                      @Value("${app.jwt.ttl-minutes:120}") long ttlMinutes) {
        this.key = buildKey(secret);
        this.ttl = Duration.ofMinutes(ttlMinutes);
    }

    private static SecretKey buildKey(String secret) {
        if (secret == null || secret.isBlank()) {
            byte[] random = new byte[MIN_KEY_BYTES];
            RANDOM.nextBytes(random);
            log.warn("app.jwt.secret is not set - using a random key. Issued tokens will be "
                    + "invalidated on restart. Set JWT_SECRET in production.");
            return Keys.hmacShaKeyFor(random);
        }
        byte[] bytes = decode(secret);
        if (bytes.length < MIN_KEY_BYTES) {
            throw new IllegalStateException("JWT secret must be at least 32 bytes long");
        }
        return Keys.hmacShaKeyFor(bytes);
    }

    private static byte[] decode(String secret) {
        try {
            byte[] decoded = Base64.getDecoder().decode(secret);
            return decoded.length >= MIN_KEY_BYTES ? decoded : secret.getBytes(StandardCharsets.UTF_8);
        } catch (IllegalArgumentException notBase64) {
            return secret.getBytes(StandardCharsets.UTF_8);
        }
    }

    public String issue(User user) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(user.getId().toString())
                .claim("email", user.getEmail())
                .claim("name", user.getDisplayName())
                // Registered claims carry epoch seconds per RFC 7519, which keeps java.time as the
                // only date API here; the library reads them back as instants.
                .claim(Claims.ISSUED_AT, now.getEpochSecond())
                .claim(Claims.EXPIRATION, now.plus(ttl).getEpochSecond())
                .signWith(key)
                .compact();
    }

    /** @return the user id encoded in a valid token, or null when the token is unusable. */
    public Long extractUserId(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(key).build()
                    .parseSignedClaims(token).getPayload();
            return Long.valueOf(claims.getSubject());
        } catch (JwtException | IllegalArgumentException invalid) {
            return null;
        }
    }

    public long ttlSeconds() {
        return ttl.toSeconds();
    }
}
