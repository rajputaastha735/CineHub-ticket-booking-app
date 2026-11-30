package com.moviebooking.repository;

// ============================================================================
// FR number(s) implemented here: FR5 (Seats), FR7 (Payment), FR10 (Cancellation)
// Description: BookingRepository providing queries to find and manage customer reservations.
// ============================================================================

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.moviebooking.model.Booking;

/**
 * BookingRepository
 * 
 * WHAT IT DOES:
 * Data access layer for Booking records.
 * 
 * WHY IT IS NEEDED:
 * Query customer bookings by ID, customer, or booking reference code (for FR10 cancellation).
 */
@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    /**
     * findByBookingNumber()
     * WHAT IT DOES: Looks up booking by reference string.
     * WHY IT IS NEEDED: For ticket retrieval (FR9) and cancellation (FR10).
     */
    Optional<Booking> findByBookingNumber(String bookingNumber);

    /**
     * findByCustomerIdOrderByIdDesc()
     * WHAT IT DOES: Returns bookings placed by a user, newest first.
     * WHY IT IS NEEDED: Displays user booking history in tickets.html.
     */
    List<Booking> findByCustomerIdOrderByIdDesc(Long customerId);
}
