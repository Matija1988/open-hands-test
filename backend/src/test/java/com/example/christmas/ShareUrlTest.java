package com.example.christmas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "app.share.base-url=http://localhost:5173/card///")
class ShareUrlTest extends ApiTestSupport {

    @Test
    void trailingSlashesInBaseUrlAreCollapsed() throws Exception {
        var sender = registerSender();

        JsonNode card = createCard(sender, "Rudolph", "Merry Christmas");

        assertThat(card.get("shareUrl").asText())
                .matches("http://localhost:5173/card/[A-Za-z0-9_-]+");
    }

    @Test
    void listedCardsUseTheSameNormalizedUrl() throws Exception {
        var sender = registerSender();
        createCard(sender, "Rudolph", "Merry Christmas");

        var response = mvc.perform(authorize(get("/api/cards"), sender.token()))
                .andReturn().getResponse();

        assertThat(read(response.getContentAsString()).get(0).get("shareUrl").asText())
                .matches("http://localhost:5173/card/[A-Za-z0-9_-]+");
    }
}
