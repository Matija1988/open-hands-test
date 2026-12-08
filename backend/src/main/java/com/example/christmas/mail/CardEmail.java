package com.example.christmas.mail;

/** Everything needed to invite a recipient: the sealed link and the code that opens it. */
public record CardEmail(
        Long cardId,
        String recipientName,
        String recipientEmail,
        String senderName,
        String shareUrl,
        String accessCode) {

    /** Stable per card, so a retried delivery is not sent twice by the provider. */
    public String idempotencyKey() {
        return "card-" + cardId;
    }
}
