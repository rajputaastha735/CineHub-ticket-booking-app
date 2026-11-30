package com.moviebooking.service;

// ============================================================================
// FR number(s) implemented here: FR5 (Seat Selection & Quota) & NFR2 (Performance SLA & Concurrency)
// Description: Unit & Integration tests for SeatService verifying auditorium grid generation,
//              seat occupancy reading, double-booking prevention, and the 30-second SLA limit.
// ============================================================================

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.moviebooking.model.Show;
import com.moviebooking.repository.ShowRepository;

/**
 * SeatServiceTest
 * 
 * Verifies seat management behaviors:
 * 1. Auditorium layout generation (rows A-J, columns 1-10) with prices.
 * 2. Cross-referencing booked seats from Booking.seatNumbers.
 * 3. Meeting the NFR2 performance SLA (< 30 seconds).
 * 4. Preventing double-booking when a seat is already held or booked.
 * 5. Validating quota matching (chosen count == selected seats count).
 */
@SpringBootTest
public class SeatServiceTest {

    @Autowired
    private SeatService seatService;

    @Autowired
    private ShowRepository showRepository;

    @Test
    @DisplayName("FR5 Positive: Generate auditorium seat matrix with booked status and pricing")
    public void testGetSeatLayout_Success() {
        Show show = showRepository.findAll().stream().findFirst().orElseThrow();
        Long showId = show.getId();

        Map<String, Object> layout = seatService.getSeatLayout(showId);

        assertNotNull(layout);
        assertEquals(showId, layout.get("showId"));
        assertNotNull(layout.get("movieName"));
        assertNotNull(layout.get("theatreName"));
        assertTrue((int) layout.get("totalSeats") > 0);

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> seats = (List<Map<String, Object>>) layout.get("seats");
        assertNotNull(seats);
        assertFalse(seats.isEmpty());

        // Verify seat structure
        Map<String, Object> firstSeat = seats.get(0);
        assertNotNull(firstSeat.get("seatCode"));
        assertNotNull(firstSeat.get("row"));
        assertNotNull(firstSeat.get("number"));
        assertNotNull(firstSeat.get("isBooked"));
    }

    @Test
    @DisplayName("NFR2 Positive: Verify seat map loading time complies with SEAT_MAP_MAX_SECONDS SLA (30s)")
    public void testGetSeatLayout_SlaPerformance() {
        Show show = showRepository.findAll().stream().findFirst().orElseThrow();
        Long showId = show.getId();

        long start = System.currentTimeMillis();
        Map<String, Object> layout = seatService.getSeatLayout(showId);
        long duration = System.currentTimeMillis() - start;

        // Must load within 30,000 ms (typically < 100 ms in H2)
        assertTrue(duration < 30000, "Seat map generation exceeded 30s SLA: " + duration + " ms");
        assertEquals(30, layout.get("seatMapMaxSeconds"));
        assertEquals(true, layout.get("slaCompliant"));
    }

    @Test
    @DisplayName("FR5 Negative: Reject seat layout query for non-existent show ID")
    public void testGetSeatLayout_InvalidShow_ThrowsException() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            seatService.getSeatLayout(99999L);
        });

        assertTrue(ex.getMessage().contains("not found with ID: 99999"));
    }

    @Test
    @DisplayName("FR5 Positive: Validate and hold available seats successfully")
    public void testValidateAndHoldSeats_Success() {
        Show show = showRepository.findAll().stream().findFirst().orElseThrow();
        Long showId = show.getId();

        // Hold available seats "J8,J9"
        Map<String, Object> result = seatService.validateAndHoldSeats(showId, "J8,J9", 2);

        assertNotNull(result);
        assertEquals(true, result.get("success"));
        assertEquals("J8,J9", result.get("seatNumbers"));
        assertEquals(2, result.get("seatCount"));
        assertTrue((double) result.get("totalAmount") > 0);
    }

    @Test
    @DisplayName("FR5 & NFR2 Negative: Prevent double-booking for already reserved or held seats")
    public void testValidateAndHoldSeats_DoubleBooking_ThrowsException() {
        Show show = showRepository.findAll().stream().findFirst().orElseThrow();
        Long showId = show.getId();

        // First customer holds seat "F5"
        seatService.validateAndHoldSeats(showId, "F5", 1);

        // Second customer attempts to hold the same seat "F5" -> must be blocked
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            seatService.validateAndHoldSeats(showId, "F5", 1);
        });

        assertTrue(ex.getMessage().contains("already been booked by another customer"),
            "Expected double-booking prevention message, got: " + ex.getMessage());
    }

    @Test
    @DisplayName("FR5 Negative: Reject seat hold when selected count does not match quota")
    public void testValidateAndHoldSeats_QuotaMismatch_ThrowsException() {
        Show show = showRepository.findAll().stream().findFirst().orElseThrow();
        Long showId = show.getId();

        // User picked quota 2 but supplied 3 seats
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            seatService.validateAndHoldSeats(showId, "H1,H2,H3", 2);
        });

        assertTrue(ex.getMessage().contains("does not match chosen number of seats"));
    }
}
