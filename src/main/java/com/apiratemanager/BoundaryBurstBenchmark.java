package com.apiratemanager;

import com.apiratemanager.limiter.RateLimitResult;
import com.apiratemanager.limiter.RateLimiter;
import com.apiratemanager.limiter.TokenBucketRateLimiter;
import java.util.HashMap;
import java.util.Map;

/** Replays one boundary-burst input against both algorithms. */
public final class BoundaryBurstBenchmark {
    private static final int REQUESTS = 50;
    private static final int LIMIT = 5;
    private static final long WINDOW_MS = 10_000;

    private BoundaryBurstBenchmark() { }

    public static void main(String[] args) {
        RateLimiter fixedWindow = new FixedWindowCounter(LIMIT, WINDOW_MS);
        RateLimiter tokenBucket = new TokenBucketRateLimiter(LIMIT, 0.5);
        int fixedAllowed = 0;
        int bucketAllowed = 0;

        for (int request = 0; request < REQUESTS; request++) {
            // 25 requests just before the 10-second boundary, then 25 just after.
            long nowMillis = request < 25 ? 9_999 : 10_000;
            if (fixedWindow.tryAcquire("free-key", nowMillis).allowed()) {
                fixedAllowed++;
            }
            if (tokenBucket.tryAcquire("free-key", nowMillis).allowed()) {
                bucketAllowed++;
            }
        }

        double excessPercent = (fixedAllowed - LIMIT) * 100.0 / LIMIT;
        System.out.println("Requests sent: " + REQUESTS);
        System.out.println("Pattern: 25 at 9999 ms, 25 at 10000 ms");
        System.out.println("Quota: " + LIMIT + " requests per 10000 ms");
        System.out.println("Token Bucket: capacity 5, refill 0.5 tokens/second");
        System.out.println("Fixed Window admitted: " + fixedAllowed);
        System.out.println("Token Bucket admitted: " + bucketAllowed);
        System.out.println("Fixed Window excess over one-window quota: "
                + (fixedAllowed - LIMIT) + " (" + excessPercent + "%)");
    }

    /** Small baseline used by this benchmark; the teammate's implementation can replace it. */
    private static final class FixedWindowCounter implements RateLimiter {
        private final long limit;
        private final long windowSizeMillis;
        private final Map<String, WindowState> clients = new HashMap<>();

        private FixedWindowCounter(long limit, long windowSizeMillis) {
            this.limit = limit;
            this.windowSizeMillis = windowSizeMillis;
        }

        @Override
        public RateLimitResult tryAcquire(String apiKey, long nowMillis) {
            long windowNumber = Math.floorDiv(nowMillis, windowSizeMillis);
            WindowState state = clients.get(apiKey);
            if (state == null || state.windowNumber != windowNumber) {
                state = new WindowState(windowNumber);
                clients.put(apiKey, state);
            }

            long retryAfterMs = (windowNumber + 1) * windowSizeMillis - nowMillis;
            if (state.count < limit) {
                state.count++;
                return new RateLimitResult(true, limit - state.count, 0);
            }
            return new RateLimitResult(false, 0, retryAfterMs);
        }
    }

    private static final class WindowState {
        private final long windowNumber;
        private long count;

        private WindowState(long windowNumber) {
            this.windowNumber = windowNumber;
        }
    }
}
