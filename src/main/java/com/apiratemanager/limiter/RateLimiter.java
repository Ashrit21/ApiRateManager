package com.apiratemanager.limiter;

/** Common contract shared by all rate-limiting algorithms. */
public interface RateLimiter {
    RateLimitResult tryAcquire(String apiKey, long nowMillis);
}
