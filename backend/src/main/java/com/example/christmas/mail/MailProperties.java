package com.example.christmas.mail;

import com.example.christmas.web.Urls;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("app.mail")
public record MailProperties(
        @DefaultValue("true") boolean enabled,
        String apiKey,
        @DefaultValue("https://app.lettr.com/api") String baseUrl,
        @DefaultValue("cards@example.com") String from,
        @DefaultValue("Christmas Cards") String fromName,
        @DefaultValue("10s") Duration timeout) {

    public MailProperties {
        baseUrl = Urls.stripTrailingSlashes(baseUrl);
    }

    /** Sending needs both a switch and a key; a blank key means the feature was never configured. */
    public boolean configured() {
        return enabled && apiKey != null && !apiKey.isBlank() && !from.isBlank();
    }
}
