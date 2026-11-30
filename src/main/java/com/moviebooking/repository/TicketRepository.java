package com.moviebooking.repository;

// ============================================================================
// FR number(s) implemented here: FR9 (Ticket Generation/Delivery), FR10 (Ticket Cancellation)
// Description: TicketRepository providing database queries for individual tickets.
// ============================================================================

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.moviebooking.model.Ticket;

/**
 * TicketRepository
 * 
 * WHAT IT DOES:
 * Data access layer for individual Ticket entities.
 * 
 * WHY IT IS NEEDED:
 * Query tickets generated for a booking (FR9) or check validity (Entry() operation).
 */
@Repository
public interface TicketRepository extends JpaRepository<Ticket, Long> {

    /**
     * findByBookingId()
     * WHAT IT DOES: Returns all tickets under a booking.
     * WHY IT IS NEEDED: Used in tickets.html to display printable tickets.
     */
    List<Ticket> findByBookingId(Long bookingId);

    /**
     * findByTicketNumber()
     * WHAT IT DOES: Looks up a ticket by its barcode number.
     * WHY IT IS NEEDED: Gate verification.
     */
    Optional<Ticket> findByTicketNumber(String ticketNumber);
}
