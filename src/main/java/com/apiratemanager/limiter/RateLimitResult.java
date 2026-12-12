package com.apiratemanager.limiter;

/** Result of checking one API request. */
public record RateLimitResult(
        boolean allowed,
        long remaining,
        long retryAfterMs
) { }
