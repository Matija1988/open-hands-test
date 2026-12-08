package com.example.christmas;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.christmas.mail.MailProperties;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class MailPropertiesTest {

    private static MailProperties properties(boolean enabled, String apiKey, String from, String baseUrl) {
        return new MailProperties(enabled, apiKey, baseUrl, from, "Christmas Cards", Duration.ofSeconds(5));
    }

    @Test
    void sendingIsOffWithoutAKey() {
        assertThat(properties(true, "", "cards@northpole.com", "https://app.lettr.com/api").configured()).isFalse();
        assertThat(properties(true, null, "cards@northpole.com", "https://app.lettr.com/api").configured()).isFalse();
        assertThat(properties(false, "key", "cards@northpole.com", "https://app.lettr.com/api").configured()).isFalse();
        assertThat(properties(true, "key", "cards@northpole.com", "https://app.lettr.com/api").configured()).isTrue();
    }

    @Test
    void flagsSendersThatNoPublicResolverCanVerify() {
        assertThat(properties(true, "k", "cards@localhost", "x").senderDomainIsUnverifiable()).isTrue();
        assertThat(properties(true, "k", "cards@christmas.card.test", "x").senderDomainIsUnverifiable()).isTrue();
        assertThat(properties(true, "k", "cards@example.test", "x").senderDomainIsUnverifiable()).isTrue();
        assertThat(properties(true, "k", "not-an-address", "x").senderDomainIsUnverifiable()).isTrue();
    }

    @Test
    void acceptsSendersOnPublicDomains() {
        assertThat(properties(true, "k", "cards@northpole.com", "x").senderDomainIsUnverifiable()).isFalse();
        assertThat(properties(true, "k", "Cards@NorthPole.co.uk", "x").senderDomainIsUnverifiable()).isFalse();
    }

    @Test
    void baseUrlLosesTrailingSlashes() {
        assertThat(properties(true, "k", "cards@northpole.com", "https://app.lettr.com/api///").baseUrl())
                .isEqualTo("https://app.lettr.com/api");
    }
}
