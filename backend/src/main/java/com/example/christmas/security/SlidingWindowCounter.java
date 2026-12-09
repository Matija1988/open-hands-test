package com.example.christmas.security;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Recent events per key, pruned on read, with a ceiling on how many keys are tracked. */
final class SlidingWindowCounter {

    private final Duration window;
    private final int maxTrackedKeys;
    private final Map<String, Bucket> events = new ConcurrentHashMap<>();

    SlidingWindowCounter(Duration window, int maxTrackedKeys) {
        this.window = window;
        this.maxTrackedKeys = maxTrackedKeys;
    }

    int count(String key) {
        Bucket bucket = events.get(key);
        return bucket == null ? 0 : bucket.count();
    }

    void record(String key) {
        bucketFor(key).ifPresent(Bucket::record);
    }

    /** Counts the event only when fewer than {@code limit} already happened in the window. */
    boolean recordIfBelow(String key, int limit) {
        return bucketFor(key).map(bucket -> bucket.recordIfBelow(limit)).orElse(true);
    }

    void reset(String key) {
        events.remove(key);
    }

    /** Empty when the key cannot be tracked, which happens only once the tracking ceiling is reached. */
    private Optional<Bucket> bucketFor(String key) {
        if (events.size() >= maxTrackedKeys && !events.containsKey(key)) {
            events.values().removeIf(Bucket::isEmpty);
            if (events.size() >= maxTrackedKeys) {
                return Optional.empty();
            }
        }
        return Optional.of(events.computeIfAbsent(key, ignored -> new Bucket(window)));
    }

    /** One key's events. The lock lives here so no caller has to synchronize on shared state. */
    private static final class Bucket {

        private final Duration window;
        private final Deque<Instant> times = new ArrayDeque<>();

        private Bucket(Duration window) {
            this.window = window;
        }

        synchronized int count() {
            prune();
            return times.size();
        }

        synchronized void record() {
            prune();
            times.addLast(Instant.now());
        }

        synchronized boolean recordIfBelow(int limit) {
            prune();
            if (times.size() >= limit) {
                return false;
            }
            times.addLast(Instant.now());
            return true;
        }

        synchronized boolean isEmpty() {
            prune();
            return times.isEmpty();
        }

        private void prune() {
            Instant cutoff = Instant.now().minus(window);
            while (!times.isEmpty() && times.peekFirst().isBefore(cutoff)) {
                times.removeFirst();
            }
        }
    }
}
