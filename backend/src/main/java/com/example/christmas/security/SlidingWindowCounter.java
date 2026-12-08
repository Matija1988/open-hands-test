package com.example.christmas.security;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Recent events per key, pruned on read, with a ceiling on how many keys are tracked. */
final class SlidingWindowCounter {

    private final Duration window;
    private final int maxTrackedKeys;
    private final Map<String, Deque<Instant>> events = new ConcurrentHashMap<>();

    SlidingWindowCounter(Duration window, int maxTrackedKeys) {
        this.window = window;
        this.maxTrackedKeys = maxTrackedKeys;
    }

    int count(String key) {
        Deque<Instant> times = events.get(key);
        if (times == null) {
            return 0;
        }
        synchronized (times) {
            prune(times);
            return times.size();
        }
    }

    void record(String key) {
        Deque<Instant> times = bucket(key);
        if (times != null) {
            synchronized (times) {
                prune(times);
                times.addLast(Instant.now());
            }
        }
    }

    /** Counts the event only when fewer than {@code limit} already happened in the window. */
    boolean recordIfBelow(String key, int limit) {
        Deque<Instant> times = bucket(key);
        if (times == null) {
            return true;
        }
        synchronized (times) {
            prune(times);
            if (times.size() >= limit) {
                return false;
            }
            times.addLast(Instant.now());
            return true;
        }
    }

    void reset(String key) {
        events.remove(key);
    }

    /** Null when the key cannot be tracked, which happens only once the tracking ceiling is reached. */
    private Deque<Instant> bucket(String key) {
        if (events.size() >= maxTrackedKeys && !events.containsKey(key)) {
            events.values().removeIf(this::isExpired);
            if (events.size() >= maxTrackedKeys) {
                return null;
            }
        }
        return events.computeIfAbsent(key, ignored -> new ArrayDeque<>());
    }

    private boolean isExpired(Deque<Instant> times) {
        synchronized (times) {
            prune(times);
            return times.isEmpty();
        }
    }

    private void prune(Deque<Instant> times) {
        Instant cutoff = Instant.now().minus(window);
        while (!times.isEmpty() && times.peekFirst().isBefore(cutoff)) {
            times.removeFirst();
        }
    }
}
