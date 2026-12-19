package com.apiratemanager.booking;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookingServiceTest {

    private BookingService.BookingRequest req(String visitor, String algo, String seatKey) {
        return new BookingService.BookingRequest(visitor, visitor, algo, "dy0", "Act", "Venue", "Sat", "5 PM",
                "7 PM", "Asha", List.of(new BookingService.SeatPick(seatKey, "Seat " + seatKey, 1000)));
    }

    @Test
    void confirmsBookingAndRejectsSameSeatForAnotherVisitor() {
        BookingService s = new BookingService();
        assertEquals(200, s.book(req("a", "token-bucket", "dy0|X|1-1")).status());
        assertEquals(409, s.book(req("b", "token-bucket", "dy0|X|1-1")).status());
        assertTrue(s.bookedSeats().contains("dy0|X|1-1"));
    }

    @Test
    void tokenBucketBlocksSixthRapidBooking() {
        BookingService s = new BookingService();
        for (int i = 1; i <= 5; i++) {
            assertEquals(200, s.book(req("a", "token-bucket", "dy0|X|1-" + i)).status());
        }
        assertEquals(429, s.book(req("a", "token-bucket", "dy0|X|1-6")).status());
    }

    @Test
    void clearingHistoryFreesSeats() {
        BookingService s = new BookingService();
        s.book(req("a", "token-bucket", "dy0|X|1-1"));
        s.clear("a");
        assertTrue(s.bookedSeats().isEmpty());
    }

    @Test
    void benchmarkEdgeScenarioShowsFixedWindowAllowingMore() {
        BookingService s = new BookingService();
        var r = s.benchmark(List.of(9500L, 9600L, 9700L, 9800L, 9900L, 10000L, 10100L, 10200L, 10300L, 10400L));
        long fixed = r.get("fixed-window").stream().filter(b -> b).count();
        long token = r.get("token-bucket").stream().filter(b -> b).count();
        assertEquals(10, fixed);
        assertEquals(5, token);
    }
}
