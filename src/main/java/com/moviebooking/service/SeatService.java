package com.moviebooking.service;

// ============================================================================
// FR number(s) implemented here: FR5 (Seat Selection & Number of Seats) & NFR2 (Performance SLA & Synchronized Seat Concurrency)
// Description: SeatService generating auditorium seat matrix (rows A-J),
//              reading booked seats from Booking.seatNumbers, calculating live prices,
//              and preventing double-booking via synchronized real-time seat validation hold logic.
// ============================================================================

/*
 * ============================================================================
 * HOW FR5 & DOUBLE-BOOKING PREVENTION WORK (VIVA EXPLANATION):
 * ----------------------------------------------------------------------------
 * 1. SEAT MATRIX GENERATION:
 *    - Each cinema theatre auditorium has a grid of seats organized by ROWS (letters
 *      A through J) and COLUMNS (numbers 1 through 10, or as configured in Theatre).
 *    - The backend calculates all seat codes (e.g., A1, A2 ... J10) and assigns the
 *      ticket price per seat from Show.pricePerSeat.
 * 
 * 2. READING BOOKED SEATS FROM DATABASE (read from Booking.seatNumbers):
 *    - The backend queries all confirmed/held bookings (BookingRepository.findAll())
 *      for the given showId.
 *    - It reads each booking's comma-separated seatNumbers (e.g. "A1,A2,B3"), splits
 *      them by commas, and compiles a Set of occupied seat codes.
 *    - In the returned JSON, seats in this Set are marked isBooked = true (rendered in
 *      dark grey/sold state on the frontend).
 * 
 * 3. DOUBLE-BOOKING CONCURRENCY PREVENTION (POST /api/bookings/hold):
 *    - When the user finishes picking seats and clicks "Proceed to Payment", the
 *      frontend calls POST /api/bookings/hold with the requested seat codes.
 *    - The backend checks the exact same occupied set in real time right before checkout.
 *    - If ANY requested seat is already booked or held, the request is immediately
 *      rejected with an error message: "Seat [X] has already been booked by another customer."
 *    - When validation passes, the seats are temporarily saved with status "HELD".
 *    - This race-condition check guarantees that two customers can NEVER book the
 *      same seat simultaneously.
 * ============================================================================
 */

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;

import com.moviebooking.model.Booking;
import com.moviebooking.model.Customer;
import com.moviebooking.model.Show;
import com.moviebooking.model.Theatre;
import com.moviebooking.repository.BookingRepository;
import com.moviebooking.repository.CustomerRepository;
import com.moviebooking.repository.ShowRepository;

/**
 * SeatService
 * 
 * WHAT IT DOES:
 * Generates the auditorium seat map (rows A-J, columns 1-10), checks occupancy from
 * confirmed bookings, validates seat availability, and prevents double-booking.
 * 
 * WHY IT IS NEEDED:
 * Fulfills Functional Requirement FR5:
 * "user can select the number of seats for the chosen movie and theatre."
 */
@Service
public class SeatService {

    // ============================================================================
    // NFR2 SLA SPECIFICATION:
    // The seat map must load within 30 seconds after selection / payment.
    // ============================================================================
    public static final int SEAT_MAP_MAX_SECONDS = 30;

    // ============================================================================
    // NFR2 CONCURRENCY CONTROL: SYNCHRONIZED SEAT-BOOKING MONITOR
    // ============================================================================
    /*
     * WHY SYNCHRONIZED SEAT-BOOKING IS NEEDED (VIVA EXPLANATION):
     * When thousands of users rush to book seats at the exact same millisecond:
     * Without synchronization, User A and User B could both read seat "A5" as free
     * simultaneously, and both would proceed to reserve it (a classic Race Condition).
     * 
     * TECHNIQUE:
     * 1. We use a synchronized block with a dedicated concurrency lock monitor (seatBookingLock).
     * 2. Only ONE thread at a time can enter the critical section to check availability
     *    and reserve the seats.
     * 3. Inside the lock:
     *      a) Re-query all currently confirmed and held seats from database.
     *      b) Check if any of the requested seats collide.
     *      c) If ANY seat is taken, throw an exception immediately (HTTP 409 Conflict).
     *      d) If all seats are available, save the HELD booking record atomically.
     * 4. This guarantees mutual exclusion and serializability: two users can NEVER
     *    take the same seat at once!
     */
    private final Object seatBookingLock = new Object();

    private final ShowRepository showRepository;
    private final BookingRepository bookingRepository;
    private final CustomerRepository customerRepository;

    public SeatService(ShowRepository showRepository,
                       BookingRepository bookingRepository,
                       CustomerRepository customerRepository) {
        this.showRepository = showRepository;
        this.bookingRepository = bookingRepository;
        this.customerRepository = customerRepository;
    }

    /**
     * getOccupiedSeatsForShow()
     * 
     * WHAT IT DOES:
     * Reads all confirmed and held bookings from Booking.seatNumbers for a given show
     * and compiles a unique Set of occupied seat codes.
     * 
     * WHY IT IS NEEDED:
     * Unified source of truth used by both getSeatLayout() and validateAndHoldSeats()
     * to eliminate discrepancies.
     * 
     * @param showId Primary key of the selected show
     * @return Set of uppercase seat codes (e.g. {"A3", "A4"})
     */
    public Set<String> getOccupiedSeatsForShow(Long showId) {
        Set<String> occupiedSeats = new HashSet<>();
        List<Booking> allBookings = bookingRepository.findAll();

        for (Booking b : allBookings) {
            if (b.getShow() != null && b.getShow().getId().equals(showId)) {
                String status = b.getStatus();
                // Include both CONFIRMED and temporary HELD bookings to prevent double-booking
                if ("CONFIRMED".equalsIgnoreCase(status) || "HELD".equalsIgnoreCase(status)) {
                    if (b.getSeatNumbers() != null && !b.getSeatNumbers().trim().isEmpty()) {
                        String[] seats = b.getSeatNumbers().split(",");
                        for (String s : seats) {
                            occupiedSeats.add(s.trim().toUpperCase());
                        }
                    }
                }
            }
        }
        return occupiedSeats;
    }

    /**
     * getSeatLayout()
     * 
     * WHAT IT DOES:
     * Generates all auditorium seats for rows A-J and columns 1-10, cross-referencing
     * all confirmed bookings in the database to identify which seats are already sold.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR5 requirement:
     * "GET /api/shows/{id}/seats returning all seats and which are already booked
     * (read from Booking.seatNumbers)"
     * 
     * @param showId Primary key of the selected show
     * @return Map containing show metadata and the list of seats with isBooked flags
     */
    public Map<String, Object> getSeatLayout(Long showId) {
        long startTime = System.currentTimeMillis();
        Show show = showRepository.findById(showId).orElse(null);
        if (show == null) {
            throw new IllegalArgumentException("Show screening not found with ID: " + showId);
        }

        Theatre theatre = show.getTheatre();
        int rowsCount = theatre.getSeatingRows() > 0 ? theatre.getSeatingRows() : 8;
        int colsCount = theatre.getSeatingColumns() > 0 ? theatre.getSeatingColumns() : 10;

        // Step 1: Read all already booked seats from Booking.seatNumbers for this show
        Set<String> occupiedSeats = getOccupiedSeatsForShow(showId);

        // Row letters A through J
        List<String> rowLetters = Arrays.asList("A", "B", "C", "D", "E", "F", "G", "H", "I", "J");
        List<Map<String, Object>> seatList = new ArrayList<>();

        // Step 2: Build the complete grid of seats (rows A-J, numbered columns 1-10)
        for (int r = 0; r < rowsCount && r < rowLetters.size(); r++) {
            String row = rowLetters.get(r);
            for (int num = 1; num <= colsCount; num++) {
                String seatCode = row + num;
                boolean isBooked = occupiedSeats.contains(seatCode);

                Map<String, Object> seat = new HashMap<>();
                seat.put("seatCode", seatCode);
                seat.put("row", row);
                seat.put("number", num);
                seat.put("isBooked", isBooked);       // true = Booked, false = Available
                seat.put("isOccupied", isBooked);     // alias for backward compatibility
                seat.put("price", show.getPricePerSeat());
                seatList.add(seat);
            }
        }

        long durationMs = System.currentTimeMillis() - startTime;
        System.out.println(">>> [NFR2 SLA Monitor] SeatService.getSeatLayout(" + showId + ") finished in " 
                + durationMs + " ms. (SLA limit: " + SEAT_MAP_MAX_SECONDS + "s)");

        // Step 3: Package complete response with show & theatre info
        Map<String, Object> response = new HashMap<>();
        response.put("showId", showId);
        response.put("movieId", show.getMovie().getId());
        response.put("movieName", show.getMovie().getMovieName());
        response.put("theatreName", theatre.getName());
        response.put("theatreLocation", theatre.getLocation());
        response.put("showTime", show.getShowTime());
        response.put("showDate", show.getShowDate());
        response.put("format", show.getFormat());
        response.put("formatType", show.getFormat());
        response.put("ticketPrice", show.getPricePerSeat());
        response.put("rowsCount", Math.min(rowsCount, rowLetters.size()));
        response.put("colsCount", colsCount);
        response.put("totalSeats", seatList.size());
        response.put("bookedCount", occupiedSeats.size());
        response.put("availableCount", seatList.size() - occupiedSeats.size());
        response.put("seats", seatList);

        // NFR2 SLA metadata metrics
        response.put("loadTimeMs", durationMs);
        response.put("seatMapMaxSeconds", SEAT_MAP_MAX_SECONDS);
        response.put("slaCompliant", durationMs <= (SEAT_MAP_MAX_SECONDS * 1000L));

        return response;
    }

    /**
     * validateAndHoldSeats()
     * 
     * WHAT IT DOES:
     * Double-Booking Prevention: Re-checks the database to ensure none of the requested
     * seats have already been booked or held by another customer.
     * When validation succeeds, creates a temporary "HELD" reservation.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR5 requirement:
     * "POST /api/bookings/hold that validates the chosen seats are still free."
     * 
     * @param showId Primary key of the show
     * @param seatNumbers Comma-separated list of selected seats (e.g. "B1,B2")
     * @param seatCount Number of seats chosen (1-10)
     * @return Map confirming success or throws IllegalArgumentException if double-booked
     */
    public Customer getCustomerById(Long id) {
        if (id == null) return null;
        return customerRepository.findById(id).orElse(null);
    }

    public Map<String, Object> validateAndHoldSeats(Long showId, String seatNumbers, int seatCount) {
        return validateAndHoldSeats(showId, seatNumbers, seatCount, null);
    }

    /**
     * validateAndHoldSeats() with optional Customer parameter.
     */
    public Map<String, Object> validateAndHoldSeats(Long showId, String seatNumbers, int seatCount, Customer customer) {
        if (showId == null) {
            throw new IllegalArgumentException("Show ID is required.");
        }
        if (seatNumbers == null || seatNumbers.trim().isEmpty()) {
            throw new IllegalArgumentException("Please select at least one seat.");
        }

        Show show = showRepository.findById(showId).orElse(null);
        if (show == null) {
            throw new IllegalArgumentException("Screening show not found.");
        }

        // Parse requested seats
        String[] requestedSeats = seatNumbers.split(",");
        if (requestedSeats.length != seatCount && seatCount > 0) {
            throw new IllegalArgumentException("Selected seat count (" + requestedSeats.length + 
                                               ") does not match chosen number of seats (" + seatCount + ").");
        }

        // ====================================================================
        // NFR2 SYNCHRONIZED SEAT-BOOKING CRITICAL SECTION:
        // By locking on seatBookingLock, concurrent requests are serialized.
        // User B cannot inspect or hold seats until User A's transaction completes!
        // ====================================================================
        synchronized (seatBookingLock) {
            // Query all existing booked or held seats for this show
            Set<String> alreadyBooked = getOccupiedSeatsForShow(showId);

            // Concurrency Race-Condition Check: Check if any requested seat is in alreadyBooked Set
            for (String seat : requestedSeats) {
                String cleanSeat = seat.trim().toUpperCase();
                if (alreadyBooked.contains(cleanSeat)) {
                    // Double-booking detected! Reject hold request
                    throw new IllegalArgumentException("Seat " + cleanSeat + 
                        " has already been booked by another customer. Please choose different seats.");
                }
            }

            // Calculate total ticket price
            double totalPrice = requestedSeats.length * show.getPricePerSeat();

            // Concurrency Hold: Create temporary HELD reservation in database to lock seats
            Customer targetCustomer = customer;
            if (targetCustomer == null) {
                targetCustomer = customerRepository.findAll().stream().findFirst().orElse(null);
            }
            String holdTimestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
            Booking holdBooking = new Booking(targetCustomer, show, seatNumbers.trim().toUpperCase(), "HELD", holdTimestamp, totalPrice);
            bookingRepository.save(holdBooking);

            Map<String, Object> holdResult = new HashMap<>();
            holdResult.put("success", true);
            holdResult.put("message", "Seats validated and held successfully.");
            holdResult.put("showId", showId);
            holdResult.put("movieName", show.getMovie().getMovieName());
            holdResult.put("theatreName", show.getTheatre().getName());
            holdResult.put("seatNumbers", seatNumbers.trim().toUpperCase());
            holdResult.put("seatCount", requestedSeats.length);
            holdResult.put("ticketPrice", show.getPricePerSeat());
            holdResult.put("totalAmount", totalPrice);

            return holdResult;
        }
    }
}
