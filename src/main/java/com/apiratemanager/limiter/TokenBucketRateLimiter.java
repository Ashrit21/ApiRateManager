package com.apiratemanager.limiter;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicReference;

/** Token Bucket limiter: each API key has its own bucket. */
public final class TokenBucketRateLimiter implements RateLimiter {
    private final long capacity;
    private final double tokensPerMillisecond;
    private final ConcurrentMap<String, Bucket> buckets = new ConcurrentHashMap<>();

    /**
     * @param capacity maximum tokens a key can store
     * @param tokensPerSecond refill speed; 0.5 means one token every two seconds
     */
    public TokenBucketRateLimiter(long capacity, double tokensPerSecond) {
        if (capacity <= 0 || !Double.isFinite(tokensPerSecond) || tokensPerSecond <= 0) {
            throw new IllegalArgumentException("Capacity and refill rate must be positive");
        }
        this.capacity = capacity;
        this.tokensPerMillisecond = tokensPerSecond / 1_000.0;
    }

    @Override
    public RateLimitResult tryAcquire(String apiKey, long nowMillis) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("apiKey must not be blank");
        }
        if (nowMillis < 0) {
            throw new IllegalArgumentException("nowMillis must not be negative");
        }

        AtomicReference<RateLimitResult> result = new AtomicReference<>();
        buckets.compute(apiKey, (key, bucket) -> {
            if (bucket == null) {
                bucket = new Bucket(capacity, nowMillis); // New keys start with a full bucket.
            } else if (nowMillis > bucket.lastRefillMillis) {
                long elapsedMillis = nowMillis - bucket.lastRefillMillis;
                double refilled = elapsedMillis * tokensPerMillisecond;
                bucket.tokens = Math.min(capacity, bucket.tokens + refilled);
                bucket.lastRefillMillis = nowMillis;
            }

            if (bucket.tokens >= 1.0) {
                bucket.tokens -= 1.0; // Spend one token to allow this request.
                result.set(new RateLimitResult(true, (long) Math.floor(bucket.tokens), 0));
            } else {
                long retryAfterMs = (long) Math.ceil(
                        (1.0 - bucket.tokens) / tokensPerMillisecond);
                result.set(new RateLimitResult(false, 0, retryAfterMs));
            }
            return bucket;
        });
        return result.get();
    }

    private static final class Bucket {
        private double tokens;
        private long lastRefillMillis;

        private Bucket(long capacity, long nowMillis) {
            this.tokens = capacity;
            this.lastRefillMillis = nowMillis;
        }
    }
}
