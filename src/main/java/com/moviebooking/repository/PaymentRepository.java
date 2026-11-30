package com.moviebooking.repository;

// ============================================================================
// FR number(s) implemented here: FR7 (Payment), FR10 (Cancellation / Refund)
// Description: PaymentRepository providing database queries for transactions.
// ============================================================================

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.moviebooking.model.Payment;

/**
 * PaymentRepository
 * 
 * WHAT IT DOES:
 * Data access layer for Payment transactions and its subclasses (Card, UPI, NetBanking).
 * 
 * WHY IT IS NEEDED:
 * Stores payment confirmation (FR7) and supports refund processing on cancellation (FR10).
 */
@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    /**
     * findByBookingId()
     * WHAT IT DOES: Retrieves payments for a booking.
     * WHY IT IS NEEDED: Used when processing refunds.
     */
    List<Payment> findByBookingId(Long bookingId);
}
