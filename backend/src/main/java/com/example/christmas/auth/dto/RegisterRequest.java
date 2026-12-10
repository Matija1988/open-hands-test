package com.example.christmas.auth.dto;

import com.example.christmas.validation.NoLinks;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Enter a valid email address")
        @Size(max = 254)
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 72, message = "Password must be 8-72 characters")
        String password,

        @NotBlank(message = "Your name is required")
        @Size(max = 60, message = "Name must be at most 60 characters")
        @NoLinks(message = "Links are not allowed in your name")
        String displayName) {
}
