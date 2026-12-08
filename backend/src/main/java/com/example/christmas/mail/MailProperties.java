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
        baseUrl = Urls.stripTrailingSlashes(baseUrl);
    }

    /** Sending needs both a switch and a key; a blank key means the feature was never configured. */
    public boolean configured() {
        return enabled && apiKey != null && !apiKey.isBlank() && !from.isBlank();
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
