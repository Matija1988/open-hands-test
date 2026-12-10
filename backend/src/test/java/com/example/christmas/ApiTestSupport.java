package com.example.christmas;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@SpringBootTest
@AutoConfigureMockMvc
abstract class ApiTestSupport {

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper json;

    protected record Session(String token, String email, String displayName) {
    }

    protected Session registerSender() throws Exception {
        return registerSender("Santa Claus");
    }

    protected Session registerSender(String displayName) throws Exception {
        String email = "sender-" + UUID.randomUUID() + "@northpole.test";
        var response = mvc.perform(postJson("/api/auth/register", null, Map.of(
                        "email", email, "password", "s3cret-Pass", "displayName", displayName)))
                .andReturn().getResponse();
        return new Session(read(response.getContentAsString()).get("token").asText(), email, displayName);
    }

    protected JsonNode createCard(Session sender, String recipientName, String message) throws Exception {
        return createCard(sender, recipientName, message, null);
    }

    protected JsonNode createCard(Session sender, String recipientName, String message, String template)
            throws Exception {
        return createCard(sender, recipientName, message, template, null);
    }

    protected JsonNode createCard(Session sender, String recipientName, String message, String template,
                                  String language) throws Exception {
        return createCard(sender, recipientName, message, template, language, null);
    }

    protected JsonNode createCard(Session sender, String recipientName, String message, String template,
                                  String language, String font) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("recipientName", recipientName);
        body.put("recipientEmail", "receiver-" + UUID.randomUUID() + "@example.test");
        body.put("message", message);
        if (template != null) {
            body.put("template", template);
        }
        if (language != null) {
            body.put("language", language);
        }
        if (font != null) {
            body.put("font", font);
        }
        var response = mvc.perform(postJson("/api/cards", sender.token(), body)).andReturn().getResponse();
        return read(response.getContentAsString());
    }

    protected MockHttpServletRequestBuilder postJson(String path, String token, Object body) throws Exception {
        var builder = MockMvcRequestBuilders.post(path)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body));
        return authorize(builder, token);
    }

    protected MockHttpServletRequestBuilder authorize(MockHttpServletRequestBuilder builder, String token) {
        return token == null ? builder : builder.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }

    protected JsonNode read(String body) throws Exception {
        return json.readTree(body);
    }
}
