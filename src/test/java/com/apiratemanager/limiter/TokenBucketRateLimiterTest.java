package com.apiratemanager.limiter;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TokenBucketRateLimiterTest {

    @Test
    void startsFullAndBlocksAfterCapacityIsUsed() {
        TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(2, 0.5);

        assertEquals(new RateLimitResult(true, 1, 0), limiter.tryAcquire("key-1", 0));
        assertEquals(new RateLimitResult(true, 0, 0), limiter.tryAcquire("key-1", 0));
        assertEquals(new RateLimitResult(false, 0, 2_000), limiter.tryAcquire("key-1", 0));
    }

    @Test
    void refillsFractionallyAndAllowsAfterEnoughTime() {
        TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(1, 0.5);

        assertTrue(limiter.tryAcquire("key-1", 0).allowed());
        RateLimitResult halfway = limiter.tryAcquire("key-1", 1_000);
        assertFalse(halfway.allowed());
        assertEquals(1_000, halfway.retryAfterMs());

        assertTrue(limiter.tryAcquire("key-1", 2_000).allowed());
    }

    @Test
    void keepsSeparateBucketsForDifferentApiKeys() {
        TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(1, 0.5);

        assertTrue(limiter.tryAcquire("key-A", 0).allowed());
        assertTrue(limiter.tryAcquire("key-B", 0).allowed());
        assertFalse(limiter.tryAcquire("key-A", 0).allowed());
    }

    @Test
    void neverRefillsAboveCapacity() {
        TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(2, 1.0);

        assertTrue(limiter.tryAcquire("key-1", 0).allowed());
        assertTrue(limiter.tryAcquire("key-1", 0).allowed());

        assertEquals(new RateLimitResult(true, 1, 0), limiter.tryAcquire("key-1", 10_000));
        assertEquals(new RateLimitResult(true, 0, 0), limiter.tryAcquire("key-1", 10_000));
        assertFalse(limiter.tryAcquire("key-1", 10_000).allowed());
    }

    @Test
    void rejectsInvalidConfiguration() {
        assertThrows(IllegalArgumentException.class,
                () -> new TokenBucketRateLimiter(0, 1.0));
        assertThrows(IllegalArgumentException.class,
                () -> new TokenBucketRateLimiter(1, 0.0));
    }

    @Test
    void rejectsBlankApiKeysAndNegativeTime() {
        TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(1, 1.0);

        assertThrows(IllegalArgumentException.class, () -> limiter.tryAcquire(" ", 0));
        assertThrows(IllegalArgumentException.class, () -> limiter.tryAcquire("key-1", -1));
    }
}
