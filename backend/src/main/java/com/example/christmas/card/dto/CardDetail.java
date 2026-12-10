package com.example.christmas.card.dto;

import com.example.christmas.card.CardFont;
import com.example.christmas.card.CardLanguage;
import com.example.christmas.card.CardTemplate;
import java.time.Instant;

public record CardDetail(
        Long id,
        String recipientName,
        String recipientEmail,
        String message,
        String shareUrl,
        Instant createdAt,
        Instant openedAt,
        int openCount,
        CardTemplate template,
        CardLanguage language,
        CardFont font) {
}
