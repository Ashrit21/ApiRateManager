package com.apiratemanager;

import com.apiratemanager.limiter.FixedWindowRateLimiter;
import com.apiratemanager.limiter.RateLimiter;
import com.apiratemanager.limiter.SlidingWindowCounterLimiter;
import com.apiratemanager.limiter.TokenBucketRateLimiter;

import java.util.LinkedHashMap;
import java.util.Map;

/** Replays the same boundary burst against all three rate-limiting algorithms. */
public final class BoundaryBurstBenchmark {
    private static final int REQUESTS = 50;
    private static final int LIMIT = 5;
    private static final long WINDOW_MS = 10_000;

    private BoundaryBurstBenchmark() { }

    public static void main(String[] args) {
        Map<String, RateLimiter> algorithms = new LinkedHashMap<>();
        algorithms.put("Fixed Window", new FixedWindowRateLimiter(LIMIT, WINDOW_MS));
        algorithms.put("Sliding Window", new SlidingWindowCounterLimiter(LIMIT, WINDOW_MS));
        algorithms.put("Token Bucket", new TokenBucketRateLimiter(LIMIT, 0.5));

        Map<String, Integer> allowedCounts = new LinkedHashMap<>();
        algorithms.keySet().forEach(name -> allowedCounts.put(name, 0));

        for (int request = 0; request < REQUESTS; request++) {
            // 25 requests just before the boundary, then 25 just after.
            long nowMillis = request < 25 ? 9_999 : 10_000;
            for (Map.Entry<String, RateLimiter> algorithm : algorithms.entrySet()) {
                if (algorithm.getValue().tryAcquire("free-tier-api-key", nowMillis).allowed()) {
                    allowedCounts.compute(algorithm.getKey(), (name, count) -> count + 1);
                }
            }
        }

        System.out.println("Requests sent: " + REQUESTS);
        System.out.println("Pattern: 25 at 9999 ms, 25 at 10000 ms");
        System.out.println("Configured quota: " + LIMIT + " requests per " + WINDOW_MS + " ms");
        for (Map.Entry<String, Integer> entry : allowedCounts.entrySet()) {
            int excess = Math.max(0, entry.getValue() - LIMIT);
            double excessPercent = excess * 100.0 / LIMIT;
            System.out.printf("%s admitted: %d; excess over quota: %d (%.0f%%)%n",
                    entry.getKey(), entry.getValue(), excess, excessPercent);
        }
    }
}
