package com.moviebooking.service;

// ============================================================================
// FR/NFR number(s) implemented here: NFR5.2 (Maintenance Mode & Scheduled Downtime Control)
// Description: MaintenanceService providing volatile boolean downtime flag,
//              thread-safe toggling, and query methods for system administrators.
// ============================================================================

/*
 * ============================================================================
 * HOW NFR5.2 MAINTENANCE MODE WORKS (VIVA EXPLANATION):
 * ----------------------------------------------------------------------------
 * 1. PURPOSE OF SCHEDULED DOWNTIME (NFR5.2):
 *    - In mission-critical financial and ticketing applications, administrators
 *      must periodically perform schema migrations, database index rebuilds,
 *      or gateway credential rotations.
 *    - Shutting down the entire JVM abruptly cancels transactions in-flight.
 *    - Instead, "Maintenance Mode" gracefully suspends incoming transactions
 *      (especially ticket payment processing) while leaving read-only queries
 *      or informational banners intact.
 * 
 * 2. THREAD SAFETY (volatile keyword):
 *    - The boolean field `downtime` is marked `volatile`.
 *    - In Java, `volatile` guarantees visibility across all CPU cores and worker
 *      threads: when an administrator toggles downtime to `true`, all incoming
 *      HTTP request threads immediately observe the updated value without caching stale state.
 * 
 * 3. BEHAVIOR WHEN DOWNTIME IS ACTIVE:
 *    - PaymentController: Rejects incoming payment requests with HTTP 503 (Service Unavailable).
 *    - HealthController (/api/health): Reports status "DOWN", causing frontend polling
 *      to reveal the red technical issues / maintenance banner.
 *    - Payment UI (payment.html / payment.js): Greys out and disables the "Pay" button
 *      to prevent users from submitting credentials during maintenance.
 * ============================================================================
 */

import org.springframework.stereotype.Service;

/**
 * MaintenanceService
 * 
 * WHAT IT DOES:
 * Stores and manages the global system maintenance downtime flag.
 * 
 * WHY IT IS NEEDED:
 * Fulfills Non-Functional Requirement NFR5.2:
 * "Add a MaintenanceService with a boolean 'downtime' flag and an admin endpoint
 * to toggle it. When downtime is true, the payment endpoint rejects requests
 * and the Pay button is disabled and greyed out."
 */
@Service
public class MaintenanceService {

    // Volatile ensures instant visibility of state changes across all concurrent HTTP worker threads
    private volatile boolean downtime = false;

    /**
     * isDowntime()
     * Checks if scheduled maintenance downtime is currently active.
     * 
     * @return true if system is in maintenance mode, false if operating normally
     */
    public boolean isDowntime() {
        return downtime;
    }

    /**
     * setDowntime()
     * Sets maintenance downtime status explicitly.
     * 
     * @param downtime true to enable maintenance mode, false to resume normal operation
     */
    public void setDowntime(boolean downtime) {
        this.downtime = downtime;
        System.out.println(">>> [NFR5.2 Maintenance Mode] Downtime flag updated to: " + this.downtime);
    }

    /**
     * toggleDowntime()
     * Inverts the current maintenance state.
     * 
     * @return the new downtime boolean state after toggling
     */
    public boolean toggleDowntime() {
        this.downtime = !this.downtime;
        System.out.println(">>> [NFR5.2 Maintenance Mode] Downtime toggled to: " + this.downtime);
        return this.downtime;
    }
}
