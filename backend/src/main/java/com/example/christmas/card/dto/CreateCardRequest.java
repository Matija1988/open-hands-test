package com.example.christmas.card.dto;

import com.example.christmas.card.CardFont;
import com.example.christmas.card.CardLanguage;
import com.example.christmas.card.CardTemplate;
import com.example.christmas.validation.NoLinks;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** {@code template}, {@code language} and {@code font} are optional so older clients keep
 * working; null falls back to CLASSIC, EN and ELEGANT. */
public record CreateCardRequest(
        @NotBlank(message = "Recipient name is required")
        @Size(max = 80, message = "Recipient name must be at most 80 characters")
        @NoLinks(message = "Links are not allowed in the recipient's name")
        String recipientName,

        @NotBlank(message = "Recipient email is required")
        @Email(message = "Enter a valid recipient email address")
        @Size(max = 254)
        String recipientEmail,

        @NotBlank(message = "Your message is required")
        @Size(max = 2000, message = "Message must be at most 2000 characters")
        @NoLinks(message = "Links are not allowed in a card")
        String message,

        CardTemplate template,

        CardLanguage language,

        CardFont font) {
}
