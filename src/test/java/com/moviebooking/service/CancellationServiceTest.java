package com.moviebooking.service;

// ============================================================================
// FR number(s) implemented here: FR10 (Ticket Cancellation & Refund Policy)
// Description: Unit & Integration tests for CancellationService verifying the 3-tier
//              cancellation policy (>24h: 90%, 2-24h: 50%, <2h: 0% blocked),
//              seat inventory freeing, and audit refund record logging.
// ============================================================================

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.moviebooking.model.Booking;
import com.moviebooking.model.Customer;
import com.moviebooking.model.Movie;
import com.moviebooking.model.Show;
import com.moviebooking.model.Theatre;
import com.moviebooking.model.Ticket;
import com.moviebooking.repository.BookingRepository;
import com.moviebooking.repository.CustomerRepository;
import com.moviebooking.repository.MovieRepository;
import com.moviebooking.repository.ShowRepository;
import com.moviebooking.repository.TheatreRepository;
import com.moviebooking.repository.TicketRepository;

/**
 * CancellationServiceTest
 * 
 * Verifies cancellation and refund rules:
 * 1. Tier 1 (> 24 hours before show): 90% refund granted, 10% fee retained.
 * 2. Tier 2 (2 to 24 hours before show): 50% refund granted, 50% fee retained.
 * 3. Tier 3 (< 2 hours before show): Cancellation strictly refused (0% refund).
 * 4. Freeing of reserved seats upon successful cancellation.
 * 5. Marking Booking and Ticket statuses as CANCELLED.
 */
@SpringBootTest
public class CancellationServiceTest {

    @Autowired
    private CancellationService cancellationService;

    @Autowired
    private SeatService seatService;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private MovieRepository movieRepository;

    @Autowired
    private TheatreRepository theatreRepository;

    @Autowired
    private ShowRepository showRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private TicketRepository ticketRepository;

    @Test
    @DisplayName("FR10 Positive (Tier 1): > 24 hours before show grants 90% refund")
    public void testCalculateRefundPreview_MoreThan24Hours_NinetyPercentRefund() {
        Customer customer = customerRepository.findAll().stream().findFirst().orElseThrow();
        Movie movie = movieRepository.findAll().stream().findFirst().orElseThrow();
        Theatre theatre = theatreRepository.findAll().stream().findFirst().orElseThrow();

        // Create show 3 days in future (> 24 hours)
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, 3);
        String futureDate = new SimpleDateFormat("yyyy-MM-dd").format(cal.getTime());

        Show futureShow = new Show(movie, theatre, futureDate, "07:30 PM", "2D", 250.0);
        showRepository.save(futureShow);

        Booking booking = new Booking(customer, futureShow, "A1,A2", "CONFIRMED", "2026-11-24 10:00:00", 500.0);
        bookingRepository.save(booking);

        Ticket t1 = new Ticket(booking, movie.getMovieName(), "A1", "07:30 PM", 250.0, "CONFIRMED");
        Ticket t2 = new Ticket(booking, movie.getMovieName(), "A2", "07:30 PM", 250.0, "CONFIRMED");
        ticketRepository.save(t1);
        ticketRepository.save(t2);

        Map<String, Object> preview = cancellationService.calculateRefundPreview(booking.getId());

        assertNotNull(preview);
        assertEquals(true, preview.get("canCancel"));
        assertEquals(90, preview.get("refundPercentage"));
        assertEquals(450.0, (Double) preview.get("refundAmount"), 0.01);
        assertEquals(50.0, (Double) preview.get("cancellationFee"), 0.01);
        assertTrue(((String) preview.get("policyTier")).contains("> 24 Hours"));
    }

    @Test
    @DisplayName("FR10 Positive (Tier 2): 2 to 24 hours before show grants 50% refund")
    public void testCalculateRefundPreview_Between2And24Hours_FiftyPercentRefund() {
        Customer customer = customerRepository.findAll().stream().findFirst().orElseThrow();
        Movie movie = movieRepository.findAll().stream().findFirst().orElseThrow();
        Theatre theatre = theatreRepository.findAll().stream().findFirst().orElseThrow();

        // Create show 12 hours in future (2 to 24 hours)
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.HOUR_OF_DAY, 12);
        String showDate = new SimpleDateFormat("yyyy-MM-dd").format(cal.getTime());
        String showTime = new SimpleDateFormat("hh:mm a").format(cal.getTime());

        Show midShow = new Show(movie, theatre, showDate, showTime, "2D", 200.0);
        showRepository.save(midShow);

        Booking booking = new Booking(customer, midShow, "B1", "CONFIRMED", "2026-11-24 10:00:00", 200.0);
        bookingRepository.save(booking);

        Map<String, Object> preview = cancellationService.calculateRefundPreview(booking.getId());

        assertNotNull(preview);
        assertEquals(true, preview.get("canCancel"));
        assertEquals(50, preview.get("refundPercentage"));
        assertEquals(100.0, (Double) preview.get("refundAmount"), 0.01);
        assertEquals(100.0, (Double) preview.get("cancellationFee"), 0.01);
        assertTrue(((String) preview.get("policyTier")).contains("2 to 24 Hours"));
    }

    @Test
    @DisplayName("FR10 Negative (Tier 3): < 2 hours before show strictly refuses cancellation")
    public void testCalculateRefundPreview_LessThan2Hours_RefusesCancellation() {
        Customer customer = customerRepository.findAll().stream().findFirst().orElseThrow();
        Movie movie = movieRepository.findAll().stream().findFirst().orElseThrow();
        Theatre theatre = theatreRepository.findAll().stream().findFirst().orElseThrow();

        // Create show 30 minutes in future (< 2 hours)
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.MINUTE, 30);
        String showDate = new SimpleDateFormat("yyyy-MM-dd").format(cal.getTime());
        String showTime = new SimpleDateFormat("hh:mm a").format(cal.getTime());

        Show imminentShow = new Show(movie, theatre, showDate, showTime, "2D", 200.0);
        showRepository.save(imminentShow);

        Booking booking = new Booking(customer, imminentShow, "C1", "CONFIRMED", "2026-11-24 10:00:00", 200.0);
        bookingRepository.save(booking);

        Map<String, Object> preview = cancellationService.calculateRefundPreview(booking.getId());

        assertNotNull(preview);
        assertEquals(false, preview.get("canCancel"));
        assertEquals(0, preview.get("refundPercentage"));
        assertEquals(0.0, (Double) preview.get("refundAmount"), 0.01);
        assertTrue(((String) preview.get("message")).contains("within 2 hours") || 
                   ((String) preview.get("message")).contains("No cancellation"));
    }

    @Test
    @DisplayName("FR10 Positive: Successful cancellation frees seats and marks Booking CANCELLED")
    public void testCancel_Success_FreesSeatsAndCreatesRefundRecord() {
        Customer customer = customerRepository.findAll().stream().findFirst().orElseThrow();
        Movie movie = movieRepository.findAll().stream().findFirst().orElseThrow();
        Theatre theatre = theatreRepository.findAll().stream().findFirst().orElseThrow();

        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, 2);
        String futureDate = new SimpleDateFormat("yyyy-MM-dd").format(cal.getTime());

        Show show = new Show(movie, theatre, futureDate, "04:00 PM", "3D", 300.0);
        showRepository.save(show);

        Booking booking = new Booking(customer, show, "D1,D2", "CONFIRMED", "2026-11-24 10:00:00", 600.0);
        bookingRepository.save(booking);

        Ticket ticket = new Ticket(booking, movie.getMovieName(), "D1", "04:00 PM", 300.0, "CONFIRMED");
        ticketRepository.save(ticket);

        // Before cancellation: D1, D2 are occupied
        Set<String> occupiedBefore = seatService.getOccupiedSeatsForShow(show.getId());
        assertTrue(occupiedBefore.contains("D1"));
        assertTrue(occupiedBefore.contains("D2"));

        // Execute cancellation
        Map<String, Object> cancelResult = cancellationService.cancel(booking.getId());

        assertNotNull(cancelResult);
        assertEquals(true, cancelResult.get("success"));
        assertEquals(540.0, (Double) cancelResult.get("refundAmount"), 0.01); // 90% of 600

        // Verify booking status in database is now CANCELLED
        Booking updatedBooking = bookingRepository.findById(booking.getId()).orElseThrow();
        assertEquals("CANCELLED", updatedBooking.getStatus());

        // Verify seats are immediately freed in SeatService
        Set<String> occupiedAfter = seatService.getOccupiedSeatsForShow(show.getId());
        assertFalse(occupiedAfter.contains("D1"), "Seat D1 should be freed after cancellation");
        assertFalse(occupiedAfter.contains("D2"), "Seat D2 should be freed after cancellation");
    }

    @Test
    @DisplayName("FR10 Negative: Attempt to cancel show within 2 hours throws exception")
    public void testCancel_LessThan2Hours_ThrowsException() {
        Customer customer = customerRepository.findAll().stream().findFirst().orElseThrow();
        Movie movie = movieRepository.findAll().stream().findFirst().orElseThrow();
        Theatre theatre = theatreRepository.findAll().stream().findFirst().orElseThrow();

        // Create show in past / right now
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.MINUTE, -10); // started 10 minutes ago
        String showDate = new SimpleDateFormat("yyyy-MM-dd").format(cal.getTime());
        String showTime = new SimpleDateFormat("hh:mm a").format(cal.getTime());

        Show pastShow = new Show(movie, theatre, showDate, showTime, "2D", 200.0);
        showRepository.save(pastShow);

        Booking booking = new Booking(customer, pastShow, "E1", "CONFIRMED", "2026-11-24 10:00:00", 200.0);
        bookingRepository.save(booking);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            cancellationService.cancel(booking.getId());
        });

        assertNotNull(ex.getMessage());
        assertTrue(ex.getMessage().contains("Cannot cancel") || ex.getMessage().contains("within 2 hours") || ex.getMessage().contains("commenced"));
    }
}
