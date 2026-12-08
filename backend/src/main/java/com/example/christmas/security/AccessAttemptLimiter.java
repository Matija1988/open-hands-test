package com.example.christmas.security;

import java.time.Duration;

/**
 * Counts recent failures per key and blocks once the limit is reached. State is in-memory, which is
 * enough for a single instance. Limits are per instance, so each call site picks its own.
 */
public class AccessAttemptLimiter {

    private final int maxAttempts;
    private final SlidingWindowCounter failures;

    public AccessAttemptLimiter(int maxAttempts, Duration window, int maxTrackedKeys) {
        this.maxAttempts = maxAttempts;
        this.failures = new SlidingWindowCounter(window, maxTrackedKeys);
    }

    public boolean isBlocked(String key) {
        return failures.count(key) >= maxAttempts;
    }

    public void recordFailure(String key) {
        failures.record(key);
    }

    public void reset(String key) {
        failures.reset(key);
    }
}
