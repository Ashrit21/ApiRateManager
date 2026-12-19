package com.apiratemanager.booking;

import com.apiratemanager.limiter.FixedWindowRateLimiter;
import com.apiratemanager.limiter.RateLimitResult;
import com.apiratemanager.limiter.RateLimiter;
import com.apiratemanager.limiter.SlidingWindowCounterLimiter;
import com.apiratemanager.limiter.TokenBucketRateLimiter;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Keeps seats and tickets in memory and lets the rate limiters guard every booking. */
@Service
public class BookingService {

    public static final int MAX_SEATS = 4;

    public record SeatPick(String key, String label, long price) { }

    public record BookingRequest(String visitorId, String apiKey, String algorithm, String showId,
                                 String act, String venue, String when, String doors, String start,
                                 String name, List<SeatPick> seats) { }

    public record Ticket(String id, String showId, String act, String venue, String when,
                         String doors, String start, List<String> seats, List<String> keys,
                         long total, String name) { }

    public record Outcome(int status, String message, Ticket ticket,
                          Map<String, RateLimitResult> limiters) { }

    private final Map<String, RateLimiter> limiters = newLimiters();
    private final Set<String> bookedKeys = ConcurrentHashMap.newKeySet();
    private final Map<String, List<Ticket>> byVisitor = new ConcurrentHashMap<>();
    private int counter = 1000;

    /** Same limits as /demo/request: 5 requests per 10 seconds, bucket of 5 refilling every 2 seconds. */
    public static Map<String, RateLimiter> newLimiters() {
        Map<String, RateLimiter> m = new LinkedHashMap<>();
        m.put("fixed-window", new FixedWindowRateLimiter(5, 10_000));
        m.put("sliding-window", new SlidingWindowCounterLimiter(5, 10_000));
        m.put("token-bucket", new TokenBucketRateLimiter(5, 0.5));
        return m;
    }

    /** Sends {@code count} clicks through all three limiters and returns the last answer of each. */
    public Map<String, RateLimitResult> probe(String apiKey, int count) {
        Map<String, RateLimitResult> out = new LinkedHashMap<>();
        for (int i = 0; i < Math.max(1, Math.min(count, 10)); i++) {
            long now = System.currentTimeMillis();
            for (Map.Entry<String, RateLimiter> e : limiters.entrySet()) {
                out.put(e.getKey(), e.getValue().tryAcquire(apiKey, now));
            }
        }
        return out;
    }

    public synchronized Outcome book(BookingRequest r) {
        if (r == null || blank(r.visitorId()) || blank(r.apiKey()) || blank(r.showId()) || blank(r.name())) {
            return new Outcome(400, "Visitor, show and name are required.", null, null);
        }
        List<SeatPick> seats = r.seats() == null ? List.of() : r.seats();
        if (seats.isEmpty() || seats.size() > MAX_SEATS) {
            return new Outcome(400, "Choose 1 to " + MAX_SEATS + " seats.", null, null);
        }
        if (r.algorithm() == null || !limiters.containsKey(r.algorithm())) {
            return new Outcome(400, "Unknown algorithm. Use fixed-window, sliding-window or token-bucket.", null, null);
        }
        Set<String> seen = new HashSet<>();
        for (SeatPick s : seats) {
            if (s == null || blank(s.key()) || !s.key().startsWith(r.showId() + "|") || !seen.add(s.key())) {
                return new Outcome(400, "Invalid seat choice.", null, null);
            }
        }

        Map<String, RateLimitResult> results = probe(r.apiKey(), 1);
        if (!results.get(r.algorithm()).allowed()) {
            return new Outcome(429, "You are booking too fast.", null, results);
        }
        for (SeatPick s : seats) {
            if (bookedKeys.contains(s.key())) {
                return new Outcome(409, "Seat " + s.label() + " was just booked by someone else. Choose another seat.", null, results);
            }
        }

        String name = r.name().trim();
        Ticket t = new Ticket("TN" + (++counter), r.showId(), clip(r.act()), clip(r.venue()), clip(r.when()),
                clip(r.doors()), clip(r.start()),
                seats.stream().map(s -> clip(s.label())).toList(),
                seats.stream().map(SeatPick::key).toList(),
                seats.stream().mapToLong(SeatPick::price).sum(),
                name.length() > 60 ? name.substring(0, 60) : name);
        bookedKeys.addAll(t.keys());
        byVisitor.computeIfAbsent(r.visitorId(), k -> new ArrayList<>()).add(0, t);
        return new Outcome(200, "Booking confirmed.", t, results);
    }

    public Set<String> bookedSeats() {
        return bookedKeys;
    }

    public List<Ticket> tickets(String visitorId) {
        return List.copyOf(byVisitor.getOrDefault(visitorId, List.of()));
    }

    /** Clears one visitor's history and frees their seats. */
    public synchronized void clear(String visitorId) {
        List<Ticket> gone = byVisitor.remove(visitorId);
        if (gone != null) {
            gone.forEach(t -> bookedKeys.removeAll(t.keys()));
        }
    }

    /** Runs fixed click times through fresh limiters, for the benchmark page. */
    public Map<String, List<Boolean>> benchmark(List<Long> times) {
        Map<String, RateLimiter> fresh = newLimiters();
        Map<String, List<Boolean>> out = new LinkedHashMap<>();
        fresh.forEach((name, limiter) -> {
            List<Boolean> list = new ArrayList<>();
            for (long t : times) {
                list.add(limiter.tryAcquire("benchmark", t).allowed());
            }
            out.put(name, list);
        });
        return out;
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }

    private static String clip(String s) {
        return s == null ? "" : s.length() > 120 ? s.substring(0, 120) : s;
    }
}
