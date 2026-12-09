package com.example.christmas;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.christmas.security.JwtService;
import com.example.christmas.user.User;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class JwtServiceTest {

    private static final String SECRET = "a-secret-that-is-long-enough-for-hmac-sha256";

    private static User sender() {
        User user = new User("rudolph@example.test", "hash", "Rudolph");
        ReflectionTestUtils.setField(user, "id", 42L);
        return user;
    }

    @Test
    void aFreshTokenCarriesTheSenderAndItsExpiry() {
        var service = new JwtService(SECRET, 120);

        String token = service.issue(sender());

        assertThat(service.extractUserId(token)).isEqualTo(42L);
        assertThat(claimsOf(token)).containsEntry("sub", "42")
                .containsEntry("email", "rudolph@example.test");
        assertThat(((Number) claimsOf(token).get("exp")).longValue())
                .isBetween(Instant.now().plusSeconds(119 * 60).getEpochSecond(),
                        Instant.now().plusSeconds(121 * 60).getEpochSecond());
    }

    @Test
    void anExpiredTokenIsRejected() {
        var service = new JwtService(SECRET, -1);

        assertThat(service.extractUserId(service.issue(sender()))).isNull();
    }

    @Test
    void aTokenSignedWithAnotherKeyIsRejected() {
        String foreign = new JwtService("another-secret-that-is-long-enough-for-hmac", 120).issue(sender());

        assertThat(new JwtService(SECRET, 120).extractUserId(foreign)).isNull();
    }

    /** Reads the payload without verifying, which is enough to inspect the claims we wrote. */
    private static java.util.Map<String, Object> claimsOf(String token) {
        String payload = token.split("\\.")[1];
        String json = new String(Base64.getUrlDecoder().decode(payload), StandardCharsets.UTF_8);
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper().readValue(json, java.util.Map.class);
        } catch (Exception failure) {
            throw new IllegalStateException(failure);
        }
    }
}
