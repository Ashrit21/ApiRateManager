package com.apiratemanager;

import com.apiratemanager.limiter.RateLimitResult;
import com.apiratemanager.limiter.RateLimiter;
import com.apiratemanager.limiter.TokenBucketRateLimiter;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RateLimitDemoController {
    private final RateLimiter rateLimiter = new TokenBucketRateLimiter(5, 0.5);

    @GetMapping("/demo/request")
    public ResponseEntity<RateLimitResult> tryRequest(
            @RequestParam String apiKey) {
        RateLimitResult result = rateLimiter.tryAcquire(
                apiKey, System.currentTimeMillis());

        if (result.allowed()) {
            return ResponseEntity.ok(result);
        }
        return ResponseEntity.status(429).body(result);
    }
}
