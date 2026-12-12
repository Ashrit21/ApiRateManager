package com.apiratemanager.limiter;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FixedWindowRateLimiterTest {

    @Test
    void allowsRequestsBelowLimit() {
        FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(3, 1000);

        RateLimitResult first = limiter.tryAcquire("client-1", 100);
        RateLimitResult second = limiter.tryAcquire("client-1", 200);
        RateLimitResult third = limiter.tryAcquire("client-1", 300);

        assertTrue(first.allowed());
        assertEquals(2, first.remaining());
        assertEquals(0, first.retryAfterMs());

        assertTrue(second.allowed());
        assertEquals(1, second.remaining());
        assertEquals(0, second.retryAfterMs());

        assertTrue(third.allowed());
        assertEquals(0, third.remaining());
        assertEquals(0, third.retryAfterMs());
    }

    @Test
    void blocksRequestAtLimit() {
        FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(2, 1000);

        assertTrue(limiter.tryAcquire("client-1", 100).allowed());
        assertTrue(limiter.tryAcquire("client-1", 200).allowed());

        RateLimitResult blocked = limiter.tryAcquire("client-1", 300);
        assertFalse(blocked.allowed());
        assertEquals(0, blocked.remaining());
        assertEquals(700, blocked.retryAfterMs());
    }

    @Test
    void resetsCounterInNewWindow() {
        FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(2, 1000);

        assertTrue(limiter.tryAcquire("client-1", 100).allowed());
        assertTrue(limiter.tryAcquire("client-1", 500).allowed());
        assertFalse(limiter.tryAcquire("client-1", 900).allowed());

        RateLimitResult nextWindowResult = limiter.tryAcquire("client-1", 1200);
        assertTrue(nextWindowResult.allowed());
        assertEquals(1, nextWindowResult.remaining());
        assertEquals(0, nextWindowResult.retryAfterMs());
    }

    @Test
    void tracksApiKeysIndependently() {
        FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(1, 1000);

        RateLimitResult keyAResult = limiter.tryAcquire("key-a", 100);
        RateLimitResult keyABlocked = limiter.tryAcquire("key-a", 200);
        RateLimitResult keyBResult = limiter.tryAcquire("key-b", 200);

        assertTrue(keyAResult.allowed());
        assertFalse(keyABlocked.allowed());

        assertTrue(keyBResult.allowed());
        assertEquals(0, keyBResult.remaining());
        assertEquals(0, keyBResult.retryAfterMs());
    }

    @Test
    void handlesExactWindowBoundary() {
        FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(1, 1000);

        RateLimitResult atEndOfFirstWindow = limiter.tryAcquire("client-1", 999);
        assertTrue(atEndOfFirstWindow.allowed());

        RateLimitResult blockedAtEndOfFirstWindow = limiter.tryAcquire("client-1", 999);
        assertFalse(blockedAtEndOfFirstWindow.allowed());
        assertEquals(1, blockedAtEndOfFirstWindow.retryAfterMs());

        RateLimitResult atStartOfSecondWindow = limiter.tryAcquire("client-1", 1000);
        assertTrue(atStartOfSecondWindow.allowed());
        assertEquals(0, atStartOfSecondWindow.remaining());
        assertEquals(0, atStartOfSecondWindow.retryAfterMs());
    }

    @Test
    void calculatesRetryAfterMsAccurately() {
        FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(1, 5000);

        assertTrue(limiter.tryAcquire("client-1", 10_000).allowed());

        RateLimitResult blockedAtStart = limiter.tryAcquire("client-1", 10_000);
        assertFalse(blockedAtStart.allowed());
        assertEquals(0, blockedAtStart.remaining());
        assertEquals(5000, blockedAtStart.retryAfterMs());

        RateLimitResult blockedMidWindow = limiter.tryAcquire("client-1", 12_345);
        assertFalse(blockedMidWindow.allowed());
        assertEquals(0, blockedMidWindow.remaining());
        assertEquals(2655, blockedMidWindow.retryAfterMs());
    }

    @Test
    void rejectsInvalidConstructorArguments() {
        assertThrows(IllegalArgumentException.class, () -> new FixedWindowRateLimiter(0, 1000));
        assertThrows(IllegalArgumentException.class, () -> new FixedWindowRateLimiter(-5, 1000));
        assertThrows(IllegalArgumentException.class, () -> new FixedWindowRateLimiter(5, 0));
        assertThrows(IllegalArgumentException.class, () -> new FixedWindowRateLimiter(5, -100));
    }

    @Test
    void rejectsInvalidApiKeys() {
        FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(5, 1000);

        assertThrows(IllegalArgumentException.class, () -> limiter.tryAcquire(null, 100));
        assertThrows(IllegalArgumentException.class, () -> limiter.tryAcquire("", 100));
        assertThrows(IllegalArgumentException.class, () -> limiter.tryAcquire("   ", 100));
    }

    @Test
    void enforcesLimitUnderConcurrentRequests() throws Exception {
        int limit = 5;
        int totalThreads = 20;
        FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(limit, 1000);

        ExecutorService executor = Executors.newFixedThreadPool(totalThreads);
        CountDownLatch readyLatch = new CountDownLatch(totalThreads);
        CountDownLatch startLatch = new CountDownLatch(1);
        List<Future<RateLimitResult>> futures = new ArrayList<>();

        try {
            for (int i = 0; i < totalThreads; i++) {
                futures.add(executor.submit(() -> {
                    readyLatch.countDown();
                    startLatch.await();
                    return limiter.tryAcquire("concurrent-client", 500);
                }));
            }

            readyLatch.await();
            startLatch.countDown();

            int allowedCount = 0;
            int blockedCount = 0;
            for (Future<RateLimitResult> future : futures) {
                RateLimitResult result = future.get();
                if (result.allowed()) {
                    allowedCount++;
                } else {
                    blockedCount++;
                    assertEquals(0, result.remaining());
                    assertEquals(500, result.retryAfterMs());
                }
            }

            assertEquals(limit, allowedCount);
            assertEquals(totalThreads - limit, blockedCount);
        } finally {
            executor.shutdownNow();
        }
    }
}
