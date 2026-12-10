package com.example.christmas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/**
 * Disabling CSRF in {@code SecurityConfig} is safe only while every credential travels in the
 * {@code Authorization} header and nothing rides on a cookie. These tests pin that premise: if a
 * cookie or a server-side session ever appears, they fail and CSRF protection has to come back.
 */
class StatelessAuthTest extends ApiTestSupport {

    @Test
    void loginSetsNoCookies() throws Exception {
        Session sender = registerSender();

        var response = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(
                                Map.of("email", sender.email(), "password", "s3cret-Pass"))))
                .andExpect(status().isOk())
                .andReturn().getResponse();

        assertThat(response.getHeader("Set-Cookie")).isNull();
        assertThat(response.getCookies()).isEmpty();
    }

    @Test
    void aForgedCookieDoesNotAuthenticateAStateChangingRequest() throws Exception {
        var response = mvc.perform(post("/api/cards")
                        .cookie(new Cookie("JSESSIONID", "forged-session"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of(
                                "recipientName", "Ana Kovac",
                                "recipientEmail", "receiver-" + UUID.randomUUID() + "@example.test",
                                "message", "Merry Christmas and a happy new year to you"))))
                .andReturn().getResponse();

        assertThat(response.getStatus()).isEqualTo(401);
    }

    @Test
    void authenticatedRequestsCreateNoServerSideSession() throws Exception {
        Session sender = registerSender();

        var result = mvc.perform(postJson("/api/cards", sender.token(), Map.of(
                        "recipientName", "Ana Kovac",
                        "recipientEmail", "receiver-" + UUID.randomUUID() + "@example.test",
                        "message", "Merry Christmas and a happy new year to you")))
                .andExpect(status().isCreated())
                .andReturn();

        assertThat(result.getRequest().getSession(false)).isNull();
        assertThat(result.getResponse().getHeader("Set-Cookie")).isNull();
    }
}
