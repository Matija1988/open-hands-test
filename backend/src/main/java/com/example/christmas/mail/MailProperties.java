package com.example.christmas.mail;

import com.example.christmas.web.Urls;
import java.time.Duration;
import java.util.Locale;
import java.util.Set;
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

    /** TLDs that no public resolver serves, so a provider can never verify a domain under them. */
    private static final Set<String> UNVERIFIABLE_TLDS =
            Set.of("test", "example", "invalid", "localhost", "local");

    public MailProperties {
        // Pasted values arrive with stray spaces or a trailing newline, which would otherwise
        // become an illegal HTTP header.
        baseUrl = Urls.stripTrailingSlashes(baseUrl.strip());
        apiKey = apiKey == null ? null : apiKey.strip();
        from = from.strip();
        fromName = fromName.strip();
    }

    /** Sending needs both a switch and a key; a blank key means the feature was never configured. */
    public boolean configured() {
        return enabled && hasUsableApiKey() && !from.isBlank();
    }

    /** Whitespace inside a key survives trimming and cannot be sent as a header, so treat it as absent. */
    public boolean hasUsableApiKey() {
        return apiKey != null && !apiKey.isBlank() && apiKey.chars().noneMatch(Character::isWhitespace);
    }

    /**
     * True when {@code from} cannot be verified in public DNS, which a live key rejects with a 400.
     * Sandbox keys rewrite the sender domain, so this is harmless when testing.
     */
    public boolean senderDomainIsUnverifiable() {
        int at = from.lastIndexOf('@');
        if (at <= 0 || at == from.length() - 1) {
            return true;
        }
        String domain = from.substring(at + 1).toLowerCase(Locale.ROOT);
        int dot = domain.lastIndexOf('.');
        return UNVERIFIABLE_TLDS.contains(dot < 0 ? domain : domain.substring(dot + 1));
    }
}
