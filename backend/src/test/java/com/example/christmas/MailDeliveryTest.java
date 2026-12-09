package com.example.christmas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.example.christmas.mail.LettrMailSender;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.slf4j.LoggerFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Exercises the real HTTP client against a stub of the Lettr API. */
class MailDeliveryTest extends ApiTestSupport {

    private static final StubMailServer MAIL = new StubMailServer();

    @DynamicPropertySource
    static void mailProperties(DynamicPropertyRegistry registry) {
        registry.add("app.mail.base-url", MAIL::baseUrl);
        registry.add("app.mail.api-key", () -> "test-key");
        registry.add("app.mail.from", () -> "cards@northpole.test");
        registry.add("app.mail.from-name", () -> "Christmas Cards");
    }

    @AfterAll
    static void stopStub() {
        MAIL.stop();
    }

    @BeforeEach
    void resetStub() {
        MAIL.clear();
    }

    private static ListAppender<ILoggingEvent> attachLogs() {
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        ((Logger) LoggerFactory.getLogger(LettrMailSender.class)).addAppender(appender);
        return appender;
    }

    private static void detachLogs(ListAppender<ILoggingEvent> appender) {
        ((Logger) LoggerFactory.getLogger(LettrMailSender.class)).detachAppender(appender);
    }

    @Test
    void creatingACardEmailsTheRecipient() throws Exception {
        var sender = registerSender("Mrs Claus");
        String recipient = "rudolph-" + UUID.randomUUID() + "@example.test";

        var response = mvc.perform(postJson("/api/cards", sender.token(), Map.of(
                        "recipientName", "Rudolph",
                        "recipientEmail", recipient,
                        "message", "Ho ho ho, see you on the roof")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.emailStatus").value("SENT"))
                .andReturn().getResponse();

        JsonNode card = read(response.getContentAsString());
        assertThat(MAIL.received()).hasSize(1);

        var sent = MAIL.received().get(0);
        assertThat(sent.method()).isEqualTo("POST");
        assertThat(sent.path()).isEqualTo("/api/emails");
        assertThat(sent.headers()).containsEntry("authorization", "Bearer test-key");
        assertThat(sent.headers()).containsEntry("idempotency-key", "card-" + card.get("id").asLong());

        JsonNode payload = json.readTree(sent.body());
        assertThat(payload.get("from").asText()).isEqualTo("cards@northpole.test");
        assertThat(payload.get("from_name").asText()).isEqualTo("Christmas Cards");
        assertThat(payload.get("to")).hasSize(1);
        assertThat(payload.get("to").get(0).asText()).isEqualTo(recipient);
        assertThat(payload.get("subject").asText()).contains("Mrs Claus");
        assertThat(payload.get("html").asText())
                .contains(card.get("shareUrl").asText())
                .contains(card.get("accessCode").asText());
        assertThat(payload.get("text").asText())
                .contains(card.get("shareUrl").asText())
                .contains(card.get("accessCode").asText());
    }

    @Test
    void theCardMessageStaysSealedAndOutOfTheEmail() throws Exception {
        var sender = registerSender("Mrs Claus");
        String secret = "the-reindeer-knows-" + UUID.randomUUID();

        var response = mvc.perform(postJson("/api/cards", sender.token(), Map.of(
                        "recipientName", "Rudolph",
                        "recipientEmail", "rudolph-" + UUID.randomUUID() + "@example.test",
                        "message", secret)))
                .andExpect(status().isCreated())
                .andReturn().getResponse();

        // The premise: the card really carries the message, so its absence below means something.
        JsonNode card = read(response.getContentAsString());
        assertThat(card.get("message").asText()).isEqualTo(secret);

        String body = MAIL.received().get(0).body();
        JsonNode payload = json.readTree(body);

        // The payload really is the invitation, so an empty body cannot satisfy the assertion below.
        assertThat(body).contains(
                card.get("shareUrl").asText(),
                card.get("accessCode").asText(),
                "Mrs Claus",
                "Rudolph");

        // The invitation never quotes the card, in any field, not just html and text.
        assertThat(body).doesNotContain(secret);
    }

    @Test
    void userInputIsEscapedInTheEmailBody() throws Exception {
        var sender = registerSender();

        mvc.perform(postJson("/api/cards", sender.token(), Map.of(
                        "recipientName", "<script>alert(1)</script>",
                        "recipientEmail", "rudolph-" + UUID.randomUUID() + "@example.test",
                        "message", "hi")))
                .andExpect(status().isCreated());

        String html = json.readTree(MAIL.received().get(0).body()).get("html").asText();
        assertThat(html).doesNotContain("<script>").contains("&lt;script&gt;");
    }

    @Test
    void aRejectedEmailStillLeavesAUsableCard() throws Exception {
        MAIL.respondWith(422, """
                {"message":"Validation failed.","error_code":"validation_error","errors":{"from":["bad domain"]}}
                """);
        var sender = registerSender();

        var response = mvc.perform(postJson("/api/cards", sender.token(), Map.of(
                        "recipientName", "Rudolph",
                        "recipientEmail", "rudolph-" + UUID.randomUUID() + "@example.test",
                        "message", "hi")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.emailStatus").value("FAILED"))
                .andReturn().getResponse();

        long id = read(response.getContentAsString()).get("id").asLong();
        mvc.perform(authorize(get("/api/cards/" + id), sender.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recipientName").value("Rudolph"));
    }

    @Test
    void aProviderOutageIsReportedAsAFailedDelivery() throws Exception {
        MAIL.respondWith(503, "{\"message\":\"Service unavailable\"}");
        var sender = registerSender();

        mvc.perform(postJson("/api/cards", sender.token(), Map.of(
                        "recipientName", "Rudolph",
                        "recipientEmail", "rudolph-" + UUID.randomUUID() + "@example.test",
                        "message", "hi")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.emailStatus").value("FAILED"));
    }

    @Test
    void providerErrorBodiesAreMaskedBeforeTheyReachTheLog() throws Exception {
        ListAppender<ILoggingEvent> appender = attachLogs();
        try {
            MAIL.respondWith(422, "{}");
            MAIL.echoRequestInErrors(true);
            var sender = registerSender();

            var response = mvc.perform(postJson("/api/cards", sender.token(), Map.of(
                            "recipientName", "Rudolph",
                            "recipientEmail", "rudolph-" + UUID.randomUUID() + "@example.test",
                            "message", "hi")))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.emailStatus").value("FAILED"))
                    .andReturn().getResponse();

            JsonNode card = read(response.getContentAsString());
            String logged = appender.list.stream()
                    .map(ILoggingEvent::getFormattedMessage)
                    .collect(Collectors.joining("\n"));

            assertThat(logged).contains("status=422").contains("[code]");
            assertThat(logged).doesNotContain(card.get("accessCode").asText());
            assertThat(logged).doesNotContain(card.get("shareUrl").asText());
            assertThat(logged).doesNotContain(card.get("shareUrl").asText().substring("http://localhost:5173/card/".length()));
        } finally {
            detachLogs(appender);
        }
    }

    @Test
    void sealingManyCardsIsThrottledPerSender() throws Exception {
        var sender = registerSender();
        for (int i = 0; i < 20; i++) {
            mvc.perform(postJson("/api/cards", sender.token(), Map.of(
                            "recipientName", "Rudolph " + i,
                            "recipientEmail", "rudolph-" + i + "-" + UUID.randomUUID() + "@example.test",
                            "message", "hi")))
                    .andExpect(status().isCreated());
        }
        assertThat(MAIL.received()).hasSize(20);

        mvc.perform(postJson("/api/cards", sender.token(), Map.of(
                        "recipientName", "One too many",
                        "recipientEmail", "rudolph-extra-" + UUID.randomUUID() + "@example.test",
                        "message", "hi")))
                .andExpect(status().isTooManyRequests());

        // The refused request neither stored a card nor mailed anyone.
        assertThat(MAIL.received()).hasSize(20);

        var otherSender = registerSender();
        mvc.perform(postJson("/api/cards", otherSender.token(), Map.of(
                        "recipientName", "Rudolph",
                        "recipientEmail", "rudolph-other-" + UUID.randomUUID() + "@example.test",
                        "message", "hi")))
                .andExpect(status().isCreated());
    }

    @Test
    void theApiKeyNeverReachesTheClient() throws Exception {
        var sender = registerSender();

        var response = mvc.perform(postJson("/api/cards", sender.token(), Map.of(
                        "recipientName", "Rudolph",
                        "recipientEmail", "rudolph-" + UUID.randomUUID() + "@example.test",
                        "message", "hi")))
                .andExpect(status().isCreated())
                .andReturn().getResponse();

        assertThat(response.getContentAsString()).doesNotContain("test-key");
    }
}
