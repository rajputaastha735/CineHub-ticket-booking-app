package com.moviebooking.repository;

// ============================================================================
// FR number(s) implemented here: Cinema Concessions / Refreshments Feature
// Description: RefreshmentCartRepository providing queries for refreshment orders.
// ============================================================================

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.moviebooking.model.RefreshmentCart;

/**
 * RefreshmentCartRepository
 * 
 * WHAT IT DOES:
 * Data access layer for RefreshmentCart.
 * 
 * WHY IT IS NEEDED:
 * Query cart by cart ID or associated booking ID.
 */
@Repository
public interface RefreshmentCartRepository extends JpaRepository<RefreshmentCart, Long> {

    /**
     * findByCartId()
     * WHAT IT DOES: Finds cart by alphanumeric code.
     * WHY IT IS NEEDED: Cart session lookup.
     */
    Optional<RefreshmentCart> findByCartId(String cartId);

    /**
     * findByBookingId()
     * WHAT IT DOES: Finds food cart attached to a booking.
     * WHY IT IS NEEDED: Displays food on ticket summary.
     */
    Optional<RefreshmentCart> findByBookingId(Long bookingId);
}
