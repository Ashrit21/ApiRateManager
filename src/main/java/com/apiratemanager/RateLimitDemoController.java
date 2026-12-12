package com.apiratemanager;

import com.apiratemanager.limiter.FixedWindowRateLimiter;
import com.apiratemanager.limiter.RateLimitResult;
import com.apiratemanager.limiter.RateLimiter;
import com.apiratemanager.limiter.SlidingWindowCounterLimiter;
import com.apiratemanager.limiter.TokenBucketRateLimiter;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class RateLimitDemoController {

    private final Map<String, RateLimiter> limiters = Map.of(
            "fixed-window", new FixedWindowRateLimiter(5, 10_000),
            "sliding-window", new SlidingWindowCounterLimiter(5, 10_000),
            "token-bucket", new TokenBucketRateLimiter(5, 0.5)
    );

    @GetMapping("/demo/request")
    public ResponseEntity<?> tryRequest(
            @RequestParam String apiKey,
            @RequestParam(defaultValue = "token-bucket") String algorithm) {

        // Validate API key
        if (apiKey.isBlank()) {
            return ResponseEntity.badRequest()
                    .body("API key must not be blank.");
        }

        RateLimiter rateLimiter = limiters.get(algorithm.toLowerCase());

        if (rateLimiter == null) {
            return ResponseEntity.badRequest()
                    .body("Unknown algorithm. Use fixed-window, sliding-window, or token-bucket.");
        }

        RateLimitResult result = rateLimiter.tryAcquire(
                apiKey, System.currentTimeMillis());

        if (result.allowed()) {
            return ResponseEntity.ok(result);
        }

        return ResponseEntity.status(429).body(result);
    }
}