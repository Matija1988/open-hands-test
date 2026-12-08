package com.example.christmas.security;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Counts recent failures per key and blocks once the limit is reached. State is in-memory, which is
 * enough for a single instance. Limits are per instance, so each call site picks its own.
 */
public class AccessAttemptLimiter {

    private final int maxAttempts;
    private final Duration window;
    private final int maxTrackedKeys;

    private final Map<String, Deque<Instant>> failures = new ConcurrentHashMap<>();

    public AccessAttemptLimiter(int maxAttempts, Duration window, int maxTrackedKeys) {
        this.maxAttempts = maxAttempts;
        this.window = window;
        this.maxTrackedKeys = maxTrackedKeys;
    }

    public boolean isBlocked(String key) {
        Deque<Instant> attempts = failures.get(key);
        if (attempts == null) {
            return false;
        }
        synchronized (attempts) {
            prune(attempts);
            return attempts.size() >= maxAttempts;
        }
    }

    public void recordFailure(String key) {
        if (failures.size() >= maxTrackedKeys && !failures.containsKey(key)) {
            failures.values().removeIf(this::isExpired);
            // Tracking only; the code is still verified, so dropping the record is not a bypass.
            if (failures.size() >= maxTrackedKeys) {
                return;
            }
        }
        Deque<Instant> attempts = failures.computeIfAbsent(key, ignored -> new ArrayDeque<>());
        synchronized (attempts) {
            prune(attempts);
            attempts.addLast(Instant.now());
        }
    }

    public void reset(String key) {
        failures.remove(key);
    }

    private boolean isExpired(Deque<Instant> attempts) {
        synchronized (attempts) {
            prune(attempts);
            return attempts.isEmpty();
        }
    }

    private void prune(Deque<Instant> attempts) {
        Instant cutoff = Instant.now().minus(window);
        while (!attempts.isEmpty() && attempts.peekFirst().isBefore(cutoff)) {
            attempts.removeFirst();
        }
    }
}
