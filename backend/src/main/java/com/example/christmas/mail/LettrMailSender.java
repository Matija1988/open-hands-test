package com.example.christmas.mail;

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
            // The provider's message is useful in logs, but the API key and the code never appear in it.
            log.warn("Card {} was rejected by the mail provider: status={} body={}",
                    email.cardId(), rejected.getStatusCode().value(), truncate(rejected.getResponseBodyAsString()));
            return EmailDelivery.FAILED;
        } catch (ResourceAccessException unreachable) {
            log.warn("Card {} could not reach the mail provider: {}", email.cardId(), unreachable.getMessage());
            return EmailDelivery.FAILED;
        }
    }

    private static String truncate(String body) {
        return body.length() <= 500 ? body : body.substring(0, 500) + "…";
    }
}
