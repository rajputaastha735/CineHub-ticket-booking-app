package com.moviebooking.controller;

// ============================================================================
// FR number(s) implemented here: FR5 (Seat Selection & Number of Seats)
// Description: SeatController exposing endpoints for auditorium seat matrix retrieval
//              and double-booking prevention validation.
// ============================================================================

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.moviebooking.service.SeatService;

/**
 * SeatController
 * 
 * WHAT IT DOES:
 * Exposes REST API endpoints for:
 *  - GET  /api/shows/{id}/seats  : Returns all seats (rows A-J) and marks booked seats.
 *  - POST /api/bookings/hold     : Validates selected seats are free to prevent double-booking.
 * 
 * WHY IT IS NEEDED:
 * Fulfills Functional Requirement FR5:
 * "Backend: SeatService with GET /api/shows/{id}/seats returning all seats and
 * which are already booked (read from Booking.seatNumbers), and POST
 * /api/bookings/hold that validates the chosen seats are still free."
 */
@RestController
@CrossOrigin(origins = "*")
public class SeatController {

    // ============================================================================
    // NFR2 SLA SPECIFICATION:
    // The seat map must load within 30 seconds after selection / payment.
    // ============================================================================
    public static final int SEAT_MAP_MAX_SECONDS = 30;

    private final SeatService seatService;

    public SeatController(SeatService seatService) {
        this.seatService = seatService;
    }

    /**
     * getShowSeats()
     * 
     * WHAT IT DOES:
     * Returns the full seat grid (rows A-J, columns 1-10) and flags which seats
     * are already booked by reading Booking.seatNumbers from the database.
     * Measures response time against the 30-second SLA limit (NFR2).
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR5 and NFR2:
     * "The seat map must load within 30 seconds after payment: measure the time
     * taken by the seat endpoint, log it, and add a comment/constant SEAT_MAP_MAX_SECONDS = 30."
     * 
     * HTTP: GET /api/shows/{id}/seats
     */
    @GetMapping("/api/shows/{id}/seats")
    public ResponseEntity<Map<String, Object>> getShowSeats(@PathVariable Long id) {
        long startTime = System.currentTimeMillis();
        try {
            Map<String, Object> layout = seatService.getSeatLayout(id);
            long durationMs = System.currentTimeMillis() - startTime;

            System.out.println(">>> [NFR2 SLA Monitor] GET /api/shows/" + id + "/seats loaded in " 
                    + durationMs + " ms. (SLA limit: " + SEAT_MAP_MAX_SECONDS + "s)");

            layout.put("loadTimeMs", durationMs);
            layout.put("seatMapMaxSeconds", SEAT_MAP_MAX_SECONDS);
            layout.put("slaCompliant", durationMs <= (SEAT_MAP_MAX_SECONDS * 1000L));

            return ResponseEntity.ok(layout);
        } catch (IllegalArgumentException e) {
            long durationMs = System.currentTimeMillis() - startTime;
            System.err.println(">>> [NFR2 SLA Monitor] GET /api/shows/" + id + "/seats failed after " + durationMs + " ms: " + e.getMessage());
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        }
    }

    /**
     * getSeatLayoutAlias()
     * Backward compatibility endpoint for /api/seats/show/{showId}.
     */
    @GetMapping("/api/seats/show/{showId}")
    public ResponseEntity<Map<String, Object>> getSeatLayoutAlias(@PathVariable Long showId) {
        return getShowSeats(showId);
    }

    /**
     * holdSeats()
     * 
     * WHAT IT DOES:
     * Receives requested seatNumbers, queries the database right before checkout,
     * and verifies none of the seats have been booked by someone else.
     * 
     * WHY IT IS NEEDED:
     * Fulfills exact FR5 prompt endpoint:
     * "POST /api/bookings/hold that validates the chosen seats are still free."
     * 
     * @param payload JSON containing "showId", "seatNumbers", "seatCount"
     * @return 200 OK on success, 409 Conflict if a seat is double-booked
     */
    @PostMapping("/api/bookings/hold")
    public ResponseEntity<Map<String, Object>> holdSeats(@RequestBody Map<String, Object> payload) {
        Map<String, Object> response = new HashMap<>();

        try {
            Long showId = null;
            if (payload.get("showId") != null) {
                showId = Long.parseLong(payload.get("showId").toString());
            }

            String seatNumbers = payload.get("seatNumbers") != null ? payload.get("seatNumbers").toString() : "";

            int seatCount = 0;
            if (payload.get("seatCount") != null) {
                seatCount = Integer.parseInt(payload.get("seatCount").toString());
            }

            com.moviebooking.model.Customer customer = null;
            if (payload.get("customerId") != null) {
                try {
                    Long cid = Long.parseLong(payload.get("customerId").toString());
                    customer = seatService.getCustomerById(cid);
                } catch (Exception ignored) {}
            }

            // Perform double-booking validation
            Map<String, Object> holdResult = seatService.validateAndHoldSeats(showId, seatNumbers, seatCount, customer);
            return ResponseEntity.ok(holdResult);

        } catch (IllegalArgumentException e) {
            // Double-booking collision or validation failure
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.CONFLICT).body(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Unable to hold seats. Please try again.");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
}
