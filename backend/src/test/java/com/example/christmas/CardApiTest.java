package com.example.christmas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

class CardApiTest extends ApiTestSupport {

    @Test
    void createRequiresAuthentication() throws Exception {
        mvc.perform(postJson("/api/cards", null, Map.of(
                        "recipientName", "Rudolph",
                        "recipientEmail", "rudolph@example.test",
                        "message", "Merry Christmas")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createdCardExposesShareUrlAndOneTimeCode() throws Exception {
        var sender = registerSender("Santa Claus");

        JsonNode card = createCard(sender, "Rudolph", "Happy holidays, Rudolph!");

        assertThat(card.get("accessCode").asText()).matches("[A-Z2-9]{4}-[A-Z2-9]{4}");
        assertThat(card.get("shareUrl").asText()).startsWith("http://localhost:5173/card/");
        assertThat(card.get("recipientName").asText()).isEqualTo("Rudolph");
    }

    @Test
    void receiverOpensCardWithCode() throws Exception {
        var sender = registerSender("Santa Claus");
        JsonNode card = createCard(sender, "Rudolph", "Happy holidays, Rudolph!");

        open(shareToken(card), card.get("accessCode").asText())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Happy holidays, Rudolph!"))
                .andExpect(jsonPath("$.senderName").value("Santa Claus"))
                .andExpect(jsonPath("$.recipientName").value("Rudolph"))
                .andExpect(jsonPath("$.openCount").value(1));
    }

    @Test
    void accessCodeIsCaseAndDashInsensitive() throws Exception {
        var sender = registerSender();
        JsonNode card = createCard(sender, "Rudolph", "Ho ho ho");

        String messyCode = card.get("accessCode").asText().replace("-", " ").toLowerCase();
        open(shareToken(card), messyCode).andExpect(status().isOk());
    }

    @Test
    void wrongCodeIsRejected() throws Exception {
        var sender = registerSender();
        JsonNode card = createCard(sender, "Rudolph", "Ho ho ho");

        open(shareToken(card), "AAAA-BBBB")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("That access code does not match this card"));
    }

    @Test
    void repeatedWrongCodesAreThrottled() throws Exception {
        var sender = registerSender();
        JsonNode card = createCard(sender, "Rudolph", "Ho ho ho");
        String shareToken = shareToken(card);

        for (int attempt = 0; attempt < 5; attempt++) {
            open(shareToken, "AAAA-BBBB").andExpect(status().isUnauthorized());
        }

        open(shareToken, "AAAA-BBBB").andExpect(status().isTooManyRequests());
        open(shareToken, card.get("accessCode").asText()).andExpect(status().isTooManyRequests());
    }

    @Test
    void senderCannotReadAnotherSendersCard() throws Exception {
        var santa = registerSender("Santa Claus");
        var grinch = registerSender("The Grinch");
        JsonNode card = createCard(santa, "Rudolph", "Ho ho ho");
        String cardId = card.get("id").asText();

        mvc.perform(authorize(get("/api/cards/" + cardId), grinch.token()))
                .andExpect(status().isNotFound());

        JsonNode grinchCards = read(mvc.perform(authorize(get("/api/cards"), grinch.token()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(grinchCards).isEmpty();
    }

    @Test
    void rotatingCodeInvalidatesPreviousCode() throws Exception {
        var sender = registerSender();
        JsonNode card = createCard(sender, "Rudolph", "Ho ho ho");
        String shareToken = shareToken(card);
        String oldCode = card.get("accessCode").asText();

        JsonNode rotated = read(mvc.perform(postJson("/api/cards/" + card.get("id").asText() + "/code",
                        sender.token(), Map.of()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        String newCode = rotated.get("accessCode").asText();

        assertThat(newCode).isNotEqualTo(oldCode);
        open(shareToken, oldCode).andExpect(status().isUnauthorized());
        open(shareToken, newCode).andExpect(status().isOk());
    }

    @Test
    void createValidatesInput() throws Exception {
        var sender = registerSender();

        mvc.perform(postJson("/api/cards", sender.token(), Map.of(
                        "recipientName", " ",
                        "recipientEmail", "not-an-email",
                        "message", "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.recipientName").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.recipientEmail").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.message").isNotEmpty());
    }

    @Test
    void unknownShareTokenReturnsNotFound() throws Exception {
        open("does-not-exist", "AAAA-BBBB").andExpect(status().isNotFound());
    }

    @Test
    void openingUpdatesSenderStats() throws Exception {
        var sender = registerSender();
        JsonNode card = createCard(sender, "Rudolph", "Ho ho ho");
        open(shareToken(card), card.get("accessCode").asText()).andExpect(status().isOk());
        open(shareToken(card), card.get("accessCode").asText()).andExpect(status().isOk());

        mvc.perform(authorize(get("/api/cards"), sender.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].openCount").value(2))
                .andExpect(jsonPath("$[0].openedAt").isNotEmpty());
    }

    @Test
    void cardListIsScopedToTheSender() throws Exception {
        var sender = registerSender("Santa Claus");
        createCard(sender, "Rudolph", "Ho ho ho");
        createCard(sender, "Dasher", "Jingle bells");

        mvc.perform(authorize(get("/api/cards"), sender.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void messageLengthIsBounded() throws Exception {
        var sender = registerSender();

        mvc.perform(postJson("/api/cards", sender.token(), Map.of(
                        "recipientName", "Rudolph",
                        "recipientEmail", "rudolph@example.test",
                        "message", "x".repeat(2001))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.message").isNotEmpty());
    }

    @Test
    void unknownApiPathReturnsNotFound() throws Exception {
        var sender = registerSender();

        mvc.perform(authorize(get("/api/does-not-exist"), sender.token()))
                .andExpect(status().isNotFound());
    }

    @Test
    void malformedCardIdReturnsBadRequest() throws Exception {
        var sender = registerSender();

        mvc.perform(authorize(get("/api/cards/not-a-number"), sender.token()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unsupportedMethodReturnsMethodNotAllowed() throws Exception {
        var sender = registerSender();

        mvc.perform(authorize(get("/api/cards/shared/abc/open"), sender.token()))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void cardsWithoutATemplateAreClassic() throws Exception {
        var sender = registerSender();

        JsonNode card = createCard(sender, "Rudolph", "Ho ho ho");

        assertThat(card.get("template").asText()).isEqualTo("CLASSIC");
    }

    @Test
    void theChosenTemplateIsStoredAndShownToTheReceiver() throws Exception {
        var sender = registerSender();
        JsonNode card = createCard(sender, "Rudolph", "Ho ho ho", "MIDNIGHT");

        assertThat(card.get("template").asText()).isEqualTo("MIDNIGHT");

        open(shareToken(card), card.get("accessCode").asText())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.template").value("MIDNIGHT"));
    }

    @Test
    void theSnowmanTemplateIsStoredAndShownToTheReceiver() throws Exception {
        var sender = registerSender();
        JsonNode card = createCard(sender, "Rudolph", "Ho ho ho", "SNOWMAN");

        assertThat(card.get("template").asText()).isEqualTo("SNOWMAN");

        open(shareToken(card), card.get("accessCode").asText())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.template").value("SNOWMAN"));
    }

    @Test
    void anUnknownTemplateIsRejected() throws Exception {
        var sender = registerSender();

        mvc.perform(postJson("/api/cards", sender.token(), Map.of(
                        "recipientName", "Rudolph",
                        "recipientEmail", "rudolph@example.test",
                        "message", "Ho ho ho",
                        "template", "TINSEL")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unknown card template"));
    }

    @Test
    void cardsWithoutALanguageAreEnglish() throws Exception {
        var sender = registerSender();

        JsonNode card = createCard(sender, "Rudolph", "Ho ho ho");

        assertThat(card.get("language").asText()).isEqualTo("EN");
    }

    @Test
    void theChosenLanguageIsStoredAndShownToTheReceiver() throws Exception {
        var sender = registerSender();
        JsonNode card = createCard(sender, "Rudolph", "Sretan Božić", "FROST", "HR");

        assertThat(card.get("language").asText()).isEqualTo("HR");

        open(shareToken(card), card.get("accessCode").asText())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.language").value("HR"));
    }

    @Test
    void anUnknownLanguageIsRejected() throws Exception {
        var sender = registerSender();

        mvc.perform(postJson("/api/cards", sender.token(), Map.of(
                        "recipientName", "Rudolph",
                        "recipientEmail", "rudolph@example.test",
                        "message", "Ho ho ho",
                        "language", "FR")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unknown card language"));
    }

    @Test
    void cardsWithoutAFontAreElegant() throws Exception {
        var sender = registerSender();

        JsonNode card = createCard(sender, "Rudolph", "Ho ho ho");

        assertThat(card.get("font").asText()).isEqualTo("ELEGANT");
    }

    @Test
    void theChosenFontIsStoredAndShownToTheReceiver() throws Exception {
        var sender = registerSender();
        JsonNode card = createCard(sender, "Rudolph", "Ho ho ho", "FROST", "HR", "SCRIPT");

        assertThat(card.get("font").asText()).isEqualTo("SCRIPT");

        open(shareToken(card), card.get("accessCode").asText())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.font").value("SCRIPT"));
    }

    @Test
    void anUnknownFontIsRejected() throws Exception {
        var sender = registerSender();

        mvc.perform(postJson("/api/cards", sender.token(), Map.of(
                        "recipientName", "Rudolph",
                        "recipientEmail", "rudolph@example.test",
                        "message", "Ho ho ho",
                        "font", "url(javascript:alert(1))")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unknown card font"));
    }

    @Test
    void cardMessageCannotCarryALink() throws Exception {
        var sender = registerSender();

        mvc.perform(postJson("/api/cards", sender.token(), Map.of(
                        "recipientName", "Rudolph",
                        "recipientEmail", "rudolph@example.test",
                        "message", "Merry Christmas! Claim your gift at https://evil.com/xmas")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.message").value("Links are not allowed in a card"));
    }

    @Test
    void recipientNameCannotCarryALink() throws Exception {
        var sender = registerSender();

        mvc.perform(postJson("/api/cards", sender.token(), Map.of(
                        "recipientName", "Rudolph www.evil.com",
                        "recipientEmail", "rudolph@example.test",
                        "message", "Ho ho ho")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.recipientName")
                        .value("Links are not allowed in the recipient's name"));
    }

    private ResultActions open(String shareToken, String code) throws Exception {
        return mvc.perform(postJson("/api/cards/shared/" + shareToken + "/open", null,
                Map.of("accessCode", code)));
    }

    private String shareToken(JsonNode card) {
        String shareUrl = card.get("shareUrl").asText();
        return shareUrl.substring(shareUrl.lastIndexOf('/') + 1);
    }
}
