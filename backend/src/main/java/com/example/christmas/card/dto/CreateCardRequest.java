package com.example.christmas.card.dto;

import com.example.christmas.card.CardLanguage;
import com.example.christmas.card.CardTemplate;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** {@code template} and {@code language} are optional so older clients keep working; null falls
 * back to CLASSIC and EN. */
public record CreateCardRequest(
        @NotBlank(message = "Recipient name is required")
        @Size(max = 80, message = "Recipient name must be at most 80 characters")
        String recipientName,

        @NotBlank(message = "Recipient email is required")
        @Email(message = "Enter a valid recipient email address")
        @Size(max = 254)
        String recipientEmail,

        @NotBlank(message = "Your message is required")
        @Size(max = 2000, message = "Message must be at most 2000 characters")
        String message,

        CardTemplate template,

        CardLanguage language) {
}
