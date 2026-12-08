package com.example.christmas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AuthApiTest extends ApiTestSupport {

    @Test
    void registerReturnsTokenAndNormalizedUser() throws Exception {
        String email = "Mixed.Case-" + UUID.randomUUID() + "@Example.Test";

        mvc.perform(postJson("/api/auth/register", null, Map.of(
                        "email", email, "password", "s3cret-Pass", "displayName", "  Mrs Claus  ")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.expiresInSeconds").value(7200))
                .andExpect(jsonPath("$.user.email").value(email.toLowerCase()))
                .andExpect(jsonPath("$.user.displayName").value("Mrs Claus"))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
    }

    @Test
    void registerRejectsDuplicateEmail() throws Exception {
        var sender = registerSender();

        mvc.perform(postJson("/api/auth/register", null, Map.of(
                        "email", sender.email(), "password", "another-Pass", "displayName", "Impostor")))
                .andExpect(status().isConflict());
    }

    @Test
    void registerRejectsWeakPassword() throws Exception {
        mvc.perform(postJson("/api/auth/register", null, Map.of(
                        "email", "weak-" + UUID.randomUUID() + "@example.test",
                        "password", "short", "displayName", "Weak")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password").isNotEmpty());
    }

    @Test
    void loginAcceptsCorrectPassword() throws Exception {
        var sender = registerSender();

        mvc.perform(postJson("/api/auth/login", null, Map.of(
                        "email", sender.email(), "password", "s3cret-Pass")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void loginRejectsWrongPasswordWithoutRevealingWhy() throws Exception {
        var sender = registerSender();

        mvc.perform(postJson("/api/auth/login", null, Map.of(
                        "email", sender.email(), "password", "wrong-password")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));

        mvc.perform(postJson("/api/auth/login", null, Map.of(
                        "email", "nobody-" + UUID.randomUUID() + "@example.test", "password", "s3cret-Pass")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    void meRequiresValidToken() throws Exception {
        var sender = registerSender();

        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(authorize(get("/api/auth/me"), "not-a-token")).andExpect(status().isUnauthorized());
        mvc.perform(authorize(get("/api/auth/me"), sender.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(sender.email()));
    }

    @Test
    void tamperedTokenIsRejected() throws Exception {
        var sender = registerSender();
        String tampered = sender.token().substring(0, sender.token().length() - 2) + "xx";

        mvc.perform(authorize(get("/api/cards"), tampered)).andExpect(status().isUnauthorized());
    }

    @Test
    void expiredOrForeignSignatureIsRejected() throws Exception {
        String foreignToken = io.jsonwebtoken.Jwts.builder()
                .subject("1")
                .signWith(io.jsonwebtoken.security.Keys.hmacShaKeyFor(
                        "a-different-secret-key-that-is-long-enough".getBytes()))
                .compact();

        mvc.perform(authorize(get("/api/cards"), foreignToken)).andExpect(status().isUnauthorized());
        assertThat(foreignToken).isNotBlank();
    }
}
