package com.example.christmas.mail;

import com.example.christmas.card.CardLanguage;

/** Everything needed to invite a recipient: the sealed link and the code that opens it. */
public record CardEmail(
        Long cardId,
        String recipientName,
        String recipientEmail,
        String senderName,
        String shareUrl,
        String accessCode,
        CardLanguage language) {

    /** The random part of the share link, masked from logs just like the code. */
    public String shareToken() {
        int slash = shareUrl.lastIndexOf('/');
        return slash < 0 ? shareUrl : shareUrl.substring(slash + 1);
    }

    /** Stable per card, so a retried delivery is not sent twice by the provider. */
    public String idempotencyKey() {
        return "card-" + cardId;
    }
}
