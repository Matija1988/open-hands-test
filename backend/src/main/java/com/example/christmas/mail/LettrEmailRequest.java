package com.example.christmas.mail;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/** Subset of the Lettr send-email payload this app needs. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record LettrEmailRequest(
        String from,
        @JsonProperty("from_name") String fromName,
        List<String> to,
        String subject,
        String html,
        String text) {
}
