package com.example.christmas;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** No API key is configured, so cards must still be created and the sender told delivery was skipped. */
class MailDisabledTest extends ApiTestSupport {

    @Test
    void cardsAreStillCreatedWhenMailIsNotConfigured() throws Exception {
        var sender = registerSender();

        mvc.perform(postJson("/api/cards", sender.token(), Map.of(
                        "recipientName", "Rudolph",
                        "recipientEmail", "rudolph-" + UUID.randomUUID() + "@example.test",
                        "message", "hi")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.emailStatus").value("DISABLED"))
                .andExpect(jsonPath("$.accessCode").isNotEmpty());
    }
}
