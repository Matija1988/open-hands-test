package com.example.christmas.auth;

import com.example.christmas.auth.dto.AuthResponse;
import com.example.christmas.auth.dto.LoginRequest;
import com.example.christmas.auth.dto.RegisterRequest;
import com.example.christmas.auth.dto.UserView;
import com.example.christmas.security.JwtService;
import com.example.christmas.security.AccessAttemptLimiter;
import com.example.christmas.user.Emails;
import com.example.christmas.user.User;
import com.example.christmas.user.UserRepository;
import com.example.christmas.web.ApiException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AccessAttemptLimiter emailLimiter;
    private final AccessAttemptLimiter addressLimiter;
    /** Compared against when the account does not exist, so both paths cost one BCrypt check. */
    private final String decoyHash;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService,
                       @Qualifier("loginEmailLimiter") AccessAttemptLimiter emailLimiter,
                       @Qualifier("loginAddressLimiter") AccessAttemptLimiter addressLimiter) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.emailLimiter = emailLimiter;
        this.addressLimiter = addressLimiter;
        this.decoyHash = passwordEncoder.encode("not-a-real-password");
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = Emails.normalize(request.email());
        if (users.existsByEmail(email)) {
            throw ApiException.conflict("An account with this email already exists");
        }
        User user = users.save(new User(email, passwordEncoder.encode(request.password()),
                request.displayName().trim()));
        return respond(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request, String clientAddress) {
        String email = Emails.normalize(request.email());
        String emailKey = "email:" + email;
        String addressKey = "address:" + clientAddress;

        if (emailLimiter.isBlocked(emailKey) || addressLimiter.isBlocked(addressKey)) {
            throw ApiException.tooManyRequests("Too many failed sign-in attempts. Please try again later.");
        }

        User user = users.findByEmail(email).orElse(null);
        String hash = user != null ? user.getPasswordHash() : decoyHash;
        boolean passwordMatches = passwordEncoder.matches(request.password(), hash);
        if (user == null || !passwordMatches) {
            // Recorded for unknown accounts too, so a 429 does not reveal whether the email exists.
            emailLimiter.recordFailure(emailKey);
            addressLimiter.recordFailure(addressKey);
            throw ApiException.unauthorized("Invalid email or password");
        }

        emailLimiter.reset(emailKey);
        return respond(user);
    }

    private AuthResponse respond(User user) {
        return new AuthResponse(jwtService.issue(user), jwtService.ttlSeconds(), UserView.from(user));
    }
}
