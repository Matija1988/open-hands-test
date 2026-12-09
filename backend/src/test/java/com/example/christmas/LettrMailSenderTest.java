package com.example.christmas;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.christmas.card.CardLanguage;
import com.example.christmas.mail.CardEmail;
import com.example.christmas.mail.EmailDelivery;
import com.example.christmas.mail.LettrMailSender;
import com.example.christmas.mail.MailProperties;
import java.time.Duration;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.example.christmas.mail.LettrMailSender;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.RestClient;

/** The "delivery never throws" guarantee has to hold for failures nobody enumerated. */
class LettrMailSenderTest {

    private static final CardEmail EMAIL = new CardEmail(7L, "Rudolph", "rudolph@example.test",
            "Santa", "http://localhost:5173/card/token-abc", "ABCD-EFGH", CardLanguage.EN);

    @Test
    void anUnexpectedClientFailureFailsTheDeliveryInsteadOfThrowing() {
        var properties = new MailProperties(true, "secret-key", "http://127.0.0.1:1/api",
                "cards@northpole.com", "Christmas Cards", Duration.ofSeconds(1));
        // The shape of the failure reported in review: an illegal header value surfaces as a plain
        // IllegalArgumentException from inside the client, not as a RestClientException.
        var sender = new LettrMailSender(RestClient.builder()
                .requestInterceptor((request, body, execution) -> {
                    throw new IllegalArgumentException(
                            "Illegal character(s) in message header value: Bearer secret-key");
                }), properties);

        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        ((Logger) LoggerFactory.getLogger(LettrMailSender.class)).addAppender(appender);
        try {
            assertThat(sender.send(EMAIL)).isEqualTo(EmailDelivery.FAILED);

            String logged = appender.list.stream()
                    .map(ILoggingEvent::getFormattedMessage)
                    .collect(Collectors.joining("\n"));
            assertThat(logged).contains("IllegalArgumentException");
            assertThat(logged).doesNotContain("secret-key");
        } finally {
            ((Logger) LoggerFactory.getLogger(LettrMailSender.class)).detachAppender(appender);
        }
    }

    @Test
    void anUnreachableEndpointFailsTheDeliveryInsteadOfThrowing() {
        var properties = new MailProperties(true, "key", "http://127.0.0.1:1/api", "cards@northpole.com",
                "Christmas Cards", Duration.ofSeconds(1));
        var sender = new LettrMailSender(RestClient.builder(), properties);

        assertThat(sender.send(EMAIL)).isEqualTo(EmailDelivery.FAILED);
    }
}
