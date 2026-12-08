package com.example.christmas.auth.dto;

public record AuthResponse(String token, long expiresInSeconds, UserView user) {
}
