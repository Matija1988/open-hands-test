package com.example.christmas.card.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OpenCardRequest(
        @NotBlank(message = "Access code is required")
        @Size(max = 32, message = "Access code is too long")
        String accessCode) {
}
