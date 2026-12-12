package com.apiratemanager.limiter;

import java.util.HashMap;
import java.util.Map;

public class FixedWindowRateLimiter implements RateLimiter {

    private final int limit;
    private final long windowDurationMs;
    private final Map<String, WindowCounter> counters = new HashMap<>();

    public FixedWindowRateLimiter(int limit, long windowDurationMs) {
        if (limit <= 0) {
            throw new IllegalArgumentException("limit must be greater than 0");
        }
        if (windowDurationMs <= 0) {
            throw new IllegalArgumentException("windowDurationMs must be greater than 0");
        }
        this.limit = limit;
        this.windowDurationMs = windowDurationMs;
    }

    @Override
    public synchronized RateLimitResult tryAcquire(String apiKey, long nowMillis) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("apiKey must not be null or blank");
        }

        long currentWindowId = Math.floorDiv(nowMillis, windowDurationMs);
        WindowCounter counter = counters.get(apiKey);

        if (counter == null) {
            counter = new WindowCounter(currentWindowId, 0);
            counters.put(apiKey, counter);
        } else if (counter.windowId != currentWindowId) {
            counter.windowId = currentWindowId;
            counter.count = 0;
        }

        if (counter.count < limit) {
            counter.count++;
            long remaining = limit - counter.count;
            return new RateLimitResult(true, remaining, 0);
        }

        long retryAfterMs = windowDurationMs - Math.floorMod(nowMillis, windowDurationMs);
        return new RateLimitResult(false, 0, retryAfterMs);
    }

    private static final class WindowCounter {
        private long windowId;
        private int count;

        private WindowCounter(long windowId, int count) {
            this.windowId = windowId;
            this.count = count;
        }
    }
}
