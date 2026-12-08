package com.example.christmas.card.dto;

import java.time.Instant;

public record SharedCardResponse(
        String recipientName,
        String senderName,
        String message,
        Instant createdAt,
        Instant openedAt,
        int openCount) {
}
