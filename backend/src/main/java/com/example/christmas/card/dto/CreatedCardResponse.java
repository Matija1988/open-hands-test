package com.example.christmas.card.dto;

import java.time.Instant;

public record CreatedCardResponse(
        Long id,
        String recipientName,
        String recipientEmail,
        String message,
        String shareUrl,
        String accessCode,
        Instant createdAt) {
}
