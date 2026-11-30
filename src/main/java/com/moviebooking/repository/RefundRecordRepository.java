package com.moviebooking.repository;

// ============================================================================
// FR number(s) implemented here: FR10 (Ticket Cancellation & Refund Record)
// Description: RefundRecordRepository providing database persistence for refunds
//              processed under the tiered cancellation policy in the "refunds" table.
// ============================================================================

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.moviebooking.model.RefundRecord;

/**
 * RefundRecordRepository
 * 
 * WHAT IT DOES:
 * Data access layer for RefundRecord entities stored in the "refunds" table.
 * 
 * WHY IT IS NEEDED:
 * Fulfills FR10 requirement: "create a refund record".
 */
@Repository
public interface RefundRecordRepository extends JpaRepository<RefundRecord, Long> {

    /**
     * findByBookingId()
     * WHAT IT DOES: Returns refund records associated with a specific booking.
     */
    List<RefundRecord> findByBookingId(Long bookingId);

    /**
     * findAllByOrderByIdDesc()
     * WHAT IT DOES: Returns all refund records with newest first for audit logs.
     */
    List<RefundRecord> findAllByOrderByIdDesc();
}
