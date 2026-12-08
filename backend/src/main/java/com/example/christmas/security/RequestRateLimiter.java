package com.example.christmas.security;

import java.time.Duration;

/**
 * Counts every request per key, not only failures, and refuses once the window is full. Used where
 * the cost is paid on the success path, such as sending mail to a third party.
 */
public class RequestRateLimiter {

    private final int maxRequests;
    private final SlidingWindowCounter requests;

    public RequestRateLimiter(int maxRequests, Duration window, int maxTrackedKeys) {
        this.maxRequests = maxRequests;
        this.requests = new SlidingWindowCounter(window, maxTrackedKeys);
    }

    /** Returns false when the caller has spent its allowance; the request is counted otherwise. */
    public boolean tryAcquire(String key) {
        return requests.recordIfBelow(key, maxRequests);
    }
}
