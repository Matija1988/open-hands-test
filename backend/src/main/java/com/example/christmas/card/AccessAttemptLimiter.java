package com.example.christmas.card;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * Throttles wrong access codes per share token so an 8-character code cannot be
 * brute-forced. State is in-memory, which is enough for a single instance.
 */
@Component
public class AccessAttemptLimiter {

    private static final int MAX_ATTEMPTS = 5;
    private static final Duration WINDOW = Duration.ofMinutes(10);
    private static final int MAX_TRACKED_KEYS = 20_000;

    private final Map<String, Deque<Instant>> attempts = new ConcurrentHashMap<>();

    public boolean isBlocked(String key) {
        Deque<Instant> failures = attempts.get(key);
        if (failures == null) {
            return false;
        }
        synchronized (failures) {
            prune(failures);
            return failures.size() >= MAX_ATTEMPTS;
        }
    }

    public void recordFailure(String key) {
        if (attempts.size() >= MAX_TRACKED_KEYS && !attempts.containsKey(key)) {
            attempts.values().removeIf(AccessAttemptLimiter::isExpired);
            // Tracking only; the code is still verified, so dropping the record is not a bypass.
            if (attempts.size() >= MAX_TRACKED_KEYS) {
                return;
            }
        }
        Deque<Instant> failures = attempts.computeIfAbsent(key, ignored -> new ArrayDeque<>());
        synchronized (failures) {
            prune(failures);
            failures.addLast(Instant.now());
        }
    }

    public void reset(String key) {
        attempts.remove(key);
    }

    private static boolean isExpired(Deque<Instant> failures) {
        synchronized (failures) {
            prune(failures);
            return failures.isEmpty();
        }
    }

    private static void prune(Deque<Instant> failures) {
        Instant cutoff = Instant.now().minus(WINDOW);
        while (!failures.isEmpty() && failures.peekFirst().isBefore(cutoff)) {
            failures.removeFirst();
        }
    }
}
