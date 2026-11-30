package com.moviebooking.repository;

// ============================================================================
// FR number(s) implemented here: FR9 (Ticket Delivery/Notification via Outbox)
// Description: OutboxRepository providing database persistence for simulated
//              dispatches in the "outbox" table.
// ============================================================================

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.moviebooking.model.OutboxMessage;

/**
 * OutboxRepository
 * 
 * WHAT IT DOES:
 * Data access layer for logged outbox messages (Email, WhatsApp, SMS).
 * 
 * WHY IT IS NEEDED:
 * Persists simulated ticket delivery records to the "outbox" table (FR9).
 */
@Repository
public interface OutboxRepository extends JpaRepository<OutboxMessage, Long> {

    /**
     * findByTicketId()
     * WHAT IT DOES: Retrieves delivery logs for a specific ticket pass.
     */
    List<OutboxMessage> findByTicketId(Long ticketId);

    /**
     * findByBookingId()
     * WHAT IT DOES: Retrieves delivery logs for a given booking.
     */
    List<OutboxMessage> findByBookingId(Long bookingId);

    /**
     * findAllByOrderByIdDesc()
     * WHAT IT DOES: Returns all outbox dispatches ordered with the newest first.
     */
    List<OutboxMessage> findAllByOrderByIdDesc();
}
