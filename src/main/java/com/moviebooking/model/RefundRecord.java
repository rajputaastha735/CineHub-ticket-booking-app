package com.moviebooking.model;

// ============================================================================
// FR number(s) implemented here: FR10 (Ticket Cancellation & Policy Refund)
// Description: RefundRecord entity persisting details of processed refunds
//              under the tiered cancellation policy in the "refunds" table.
// ============================================================================

/*
 * ============================================================================
 * HOW THE REFUND RECORD WORKS (VIVA EXPLANATION):
 * ----------------------------------------------------------------------------
 * 1. REFUND AUDIT TRAIL:
 *    - Whenever a customer cancels a ticket or booking prior to showtime, a
 *      RefundRecord is created to maintain a complete financial audit trail.
 * 
 * 2. CANCELLATION POLICY MAPPING (FR10):
 *    - More than 24 hours prior -> 90% Refund (10% nominal retention)
 *    - 2 to 24 hours prior      -> 50% Refund (50% retention)
 *    - Less than 2 hours prior  -> 0% (No cancellation permitted)
 * 
 * 3. ATTRIBUTES STORED:
 *    - originalAmount: Total ticket price paid by customer.
 *    - refundPercentage: Applied tier percentage (90% or 50%).
 *    - cancellationFee: Nominal fee retained by the cinema.
 *    - refundAmount: Net credit returned to customer's payment method.
 * ============================================================================
 */

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * RefundRecord
 * 
 * WHAT IT DOES:
 * Stores audit records of customer refunds generated upon ticket cancellation.
 * 
 * WHY IT IS NEEDED:
 * Fulfills FR10 requirement: "create a refund record".
 */
@Entity
@Table(name = "refunds")
public class RefundRecord {

    // Primary key identifier
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Associated Booking ID
    private Long bookingId;

    // Associated Ticket ID (or 0 if whole booking cancelled)
    private Long ticketId;

    // Human-readable booking reference (e.g. "BK-1001")
    private String bookingNumber;

    // Ticket barcode number
    private String ticketNumber;

    // Movie title
    private String movieName;

    // Reserved seat identifiers (e.g. "B1, B2")
    private String seatNumbers;

    // Original payment total in INR
    private double originalAmount;

    // Applied policy refund percentage (90, 50, 0)
    private int refundPercentage;

    // Cinema cancellation fee retained
    private double cancellationFee;

    // Net refund credited to customer
    private double refundAmount;

    // Policy tier text (e.g. "> 24h before show (90% Refund)")
    private String policyTier;

    // Refund status: "PROCESSED", "PENDING"
    private String status;

    // Target refund channel (e.g. "ORIGINAL_PAYMENT_METHOD")
    private String refundMethod;

    // Timestamp when cancellation occurred
    private String processedAt;

    public RefundRecord() {
    }

    public RefundRecord(Long bookingId, Long ticketId, String bookingNumber, String ticketNumber,
                        String movieName, String seatNumbers, double originalAmount,
                        int refundPercentage, double cancellationFee, double refundAmount,
                        String policyTier, String status, String refundMethod, String processedAt) {
        this.bookingId = bookingId;
        this.ticketId = ticketId;
        this.bookingNumber = bookingNumber;
        this.ticketNumber = ticketNumber;
        this.movieName = movieName;
        this.seatNumbers = seatNumbers;
        this.originalAmount = originalAmount;
        this.refundPercentage = refundPercentage;
        this.cancellationFee = cancellationFee;
        this.refundAmount = refundAmount;
        this.policyTier = policyTier;
        this.status = status;
        this.refundMethod = refundMethod;
        this.processedAt = processedAt;
    }

    // ------------------------------------------------------------------------
    // Standard Getters and Setters (Plain Java, No Lombok)
    // ------------------------------------------------------------------------

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getBookingId() {
        return bookingId;
    }

    public void setBookingId(Long bookingId) {
        this.bookingId = bookingId;
    }

    public Long getTicketId() {
        return ticketId;
    }

    public void setTicketId(Long ticketId) {
        this.ticketId = ticketId;
    }

    public String getBookingNumber() {
        return bookingNumber;
    }

    public void setBookingNumber(String bookingNumber) {
        this.bookingNumber = bookingNumber;
    }

    public String getTicketNumber() {
        return ticketNumber;
    }

    public void setTicketNumber(String ticketNumber) {
        this.ticketNumber = ticketNumber;
    }

    public String getMovieName() {
        return movieName;
    }

    public void setMovieName(String movieName) {
        this.movieName = movieName;
    }

    public String getSeatNumbers() {
        return seatNumbers;
    }

    public void setSeatNumbers(String seatNumbers) {
        this.seatNumbers = seatNumbers;
    }

    public double getOriginalAmount() {
        return originalAmount;
    }

    public void setOriginalAmount(double originalAmount) {
        this.originalAmount = originalAmount;
    }

    public int getRefundPercentage() {
        return refundPercentage;
    }

    public void setRefundPercentage(int refundPercentage) {
        this.refundPercentage = refundPercentage;
    }

    public double getCancellationFee() {
        return cancellationFee;
    }

    public void setCancellationFee(double cancellationFee) {
        this.cancellationFee = cancellationFee;
    }

    public double getRefundAmount() {
        return refundAmount;
    }

    public void setRefundAmount(double refundAmount) {
        this.refundAmount = refundAmount;
    }

    public String getPolicyTier() {
        return policyTier;
    }

    public void setPolicyTier(String policyTier) {
        this.policyTier = policyTier;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getRefundMethod() {
        return refundMethod;
    }

    public void setRefundMethod(String refundMethod) {
        this.refundMethod = refundMethod;
    }

    public String getProcessedAt() {
        return processedAt;
    }

    public void setProcessedAt(String processedAt) {
        this.processedAt = processedAt;
    }
}
