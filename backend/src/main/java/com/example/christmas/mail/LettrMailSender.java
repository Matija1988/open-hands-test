package com.example.christmas.mail;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * Posts to Lettr's REST API. Delivery never throws: a provider outage must not lose a card the
 * sender already wrote, so failures are logged and reported back as {@link EmailDelivery#FAILED}.
 */
@Component
public class LettrMailSender implements MailSender {

    private static final Logger log = LoggerFactory.getLogger(LettrMailSender.class);

    private final RestClient client;
    private final MailProperties properties;

    public LettrMailSender(RestClient.Builder builder, MailProperties properties) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(properties.timeout());
        requestFactory.setReadTimeout(properties.timeout());
        this.client = builder.baseUrl(properties.baseUrl()).requestFactory(requestFactory).build();
        this.properties = properties;
    }

    @PostConstruct
    void reportConfiguration() {
        if (!properties.configured()) {
            if (properties.enabled() && properties.apiKey() != null && !properties.apiKey().isBlank()) {
                log.warn("Email delivery is off: LETTR_API_KEY contains whitespace and was ignored");
            } else {
                log.info("Email delivery is off: no LETTR_API_KEY, or MAIL_ENABLED=false");
            }
            return;
        }
        log.info("Email delivery on: sending as {} via {}", properties.from(), properties.baseUrl());
        if (properties.senderDomainIsUnverifiable()) {
            log.warn("MAIL_FROM={} cannot be verified in public DNS, so a live key will reject every send "
                    + "with a 400 sender-domain error. Sandbox keys rewrite the sender domain and are unaffected.",
                    properties.from());
        }
    }

    @Override
    public EmailDelivery send(CardEmail email) {
        if (!properties.configured()) {
            return EmailDelivery.DISABLED;
        }
        try {
            client.post()
                    .uri("/emails")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.apiKey())
                    .header("Idempotency-Key", email.idempotencyKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(CardEmailContent.request(properties, email))
                    .retrieve()
                    .toBodilessEntity();
            log.info("Card {} mailed to its recipient", email.cardId());
            return EmailDelivery.SENT;
        } catch (RestClientResponseException rejected) {
            log.warn("Card {} was rejected by the mail provider: status={} body={}",
                    email.cardId(), rejected.getStatusCode().value(),
                    mask(rejected.getResponseBodyAsString(), email));
            return EmailDelivery.FAILED;
        } catch (ResourceAccessException unreachable) {
            log.warn("Card {} could not reach the mail provider: {}", email.cardId(), unreachable.getMessage());
            return EmailDelivery.FAILED;
        } catch (RuntimeException unexpected) {
            // The guarantee is structural, not a list of known subclasses: a malformed request or an
            // unexpected client failure must still leave the sender with their card. The message can
            // quote the offending header value, which is the API key, so only the type is logged.
            log.warn("Card {} could not be mailed ({}); the card itself is unaffected",
                    email.cardId(), unexpected.getClass().getSimpleName());
            return EmailDelivery.FAILED;
        }
    }

    /**
     * Provider bodies can quote request fields, including the link and the code, so both are masked
     * before anything reaches the log.
     */
    private static String mask(String body, CardEmail email) {
        String masked = body
                .replace(email.accessCode(), "[code]")
                .replace(email.shareToken(), "[token]")
                .replace(email.shareUrl(), "[link]");
        return masked.length() <= 500 ? masked : masked.substring(0, 500) + "…";
    }
}
