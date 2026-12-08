package com.example.christmas.auth;

import com.example.christmas.auth.dto.AuthResponse;
import com.example.christmas.auth.dto.LoginRequest;
import com.example.christmas.auth.dto.RegisterRequest;
import com.example.christmas.auth.dto.UserView;
import com.example.christmas.user.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        return authService.login(request, http.getRemoteAddr());
    }

    @GetMapping("/me")
    public UserView me(@AuthenticationPrincipal User user) {
        return UserView.from(user);
    }
}
