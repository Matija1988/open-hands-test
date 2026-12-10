package com.example.christmas.card.dto;

import com.example.christmas.mail.EmailDelivery;
import com.example.christmas.card.CardFont;
import com.example.christmas.card.CardLanguage;
import com.example.christmas.card.CardTemplate;
import java.time.Instant;

public record CreatedCardResponse(
        Long id,
        String recipientName,
        String recipientEmail,
        String message,
        String shareUrl,
        String accessCode,
        Instant createdAt,
        EmailDelivery emailStatus,
        CardTemplate template,
        CardLanguage language,
        CardFont font) {
}
