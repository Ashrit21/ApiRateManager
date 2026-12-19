package com.apiratemanager.booking;

import com.apiratemanager.limiter.RateLimitResult;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api")
public class BookingController {

    private final BookingService service;

    public BookingController(BookingService service) {
        this.service = service;
    }

    public record BenchmarkRequest(List<Long> times) { }

    @PostMapping("/book")
    public ResponseEntity<BookingService.Outcome> book(@RequestBody BookingService.BookingRequest request) {
        BookingService.Outcome outcome = service.book(request);
        return ResponseEntity.status(outcome.status()).body(outcome);
    }

    /** Sends clicks through all three limiters without booking anything. */
    @GetMapping("/probe")
    public Map<String, RateLimitResult> probe(@RequestParam String apiKey,
                                              @RequestParam(defaultValue = "1") int count) {
        return service.probe(apiKey, count);
    }

    @GetMapping("/booked")
    public Set<String> booked() {
        return service.bookedSeats();
    }

    @GetMapping("/tickets")
    public List<BookingService.Ticket> tickets(@RequestParam String visitorId) {
        return service.tickets(visitorId);
    }

    @DeleteMapping("/tickets")
    public ResponseEntity<Void> clear(@RequestParam String visitorId) {
        service.clear(visitorId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/benchmark")
    public ResponseEntity<?> benchmark(@RequestBody BenchmarkRequest request) {
        if (request.times() == null || request.times().isEmpty() || request.times().size() > 200) {
            return ResponseEntity.badRequest().body("Send 1 to 200 click times.");
        }
        return ResponseEntity.ok(service.benchmark(request.times()));
    }
}
