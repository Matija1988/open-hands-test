package com.example.christmas.card.dto;

import java.time.Instant;

public record CardSummary(
        Long id,
        String recipientName,
        String recipientEmail,
        String shareUrl,
        Instant createdAt,
        Instant openedAt,
        int openCount) {
}
