package com.example.christmas.config;

import com.example.christmas.security.AccessAttemptLimiter;
import com.example.christmas.security.RequestRateLimiter;
import java.time.Duration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Separate limiter instances per call site: sharing one would let a burst of wrong sign-ins lock
 * out card links, and the address bucket needs a higher ceiling than a single account.
 */
@Configuration
public class RateLimitConfig {

    private static final Duration WINDOW = Duration.ofMinutes(10);
    private static final int MAX_TRACKED_KEYS = 20_000;

    @Bean
    public AccessAttemptLimiter cardCodeLimiter() {
        return new AccessAttemptLimiter(5, WINDOW, MAX_TRACKED_KEYS);
    }

    @Bean
    public AccessAttemptLimiter loginEmailLimiter() {
        return new AccessAttemptLimiter(5, WINDOW, MAX_TRACKED_KEYS);
    }

    /**
     * Sealing a card sends mail from the verified sender domain, so the success path is the costly
     * one and has to be counted, not just failures.
     */
    @Bean
    public RequestRateLimiter cardCreateLimiter() {
        return new RequestRateLimiter(20, WINDOW, MAX_TRACKED_KEYS);
    }

    /** Many users can share one address behind NAT, so allow more failures per address. */
    @Bean
    public AccessAttemptLimiter loginAddressLimiter() {
        return new AccessAttemptLimiter(20, WINDOW, MAX_TRACKED_KEYS);
    }
}
