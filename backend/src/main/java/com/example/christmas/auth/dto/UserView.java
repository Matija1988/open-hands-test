package com.example.christmas.auth.dto;

import com.example.christmas.user.User;

public record UserView(Long id, String email, String displayName) {

    public static UserView from(User user) {
        return new UserView(user.getId(), user.getEmail(), user.getDisplayName());
    }
}
