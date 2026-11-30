package com.moviebooking.model;

// ============================================================================
// FR number(s) implemented here: FR7 (Payment Processing)
// Description: Base Payment entity demonstrating object-oriented inheritance
//              as defined in the UML Class Diagram.
// ============================================================================

import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorType;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/*
 * ============================================================================
 * UML CLASS DIAGRAM MAPPING:
 * +-------------------------------------------------------------------------+
 * |                                 PAYMENT                                 |
 * +-------------------------------------------------------------------------+
 * | + id / Payment_ID: Long                                                 |
 * | + booking: Booking (Many-to-One association)                            |
 * | + amount: double                                                        |
 * | + method: String ("CARD", "UPI", "NET_BANKING")                         |
 * | + status: String ("SUCCESS", "PENDING", "FAILED", "REFUNDED")           |
 * +-------------------------------------------------------------------------+
 * | + Confirmation(): boolean                                               |
 * +-------------------------------------------------------------------------+
 * Generalization / Inheritance Hierarchy (Subclasses):
 *  - CARD        ---> CardPayment       (name, cardNumber, expiryDate, cvv)
 *  - UPI         ---> UpiPayment        (upiId)
 *  - Net Banking ---> NetBankingPayment (bankName, accountHolderName)
 * Associations:
 *  - 1 Payment ---> 1 Booking (Settles payment for a reservation)
 * ============================================================================
 */
@Entity
@Table(name = "payments")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "payment_type", discriminatorType = DiscriminatorType.STRING)
public class Payment {

    // Primary key identifier (matches UML Payment_ID)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // The booking this transaction settles
    @ManyToOne
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    // Transaction amount in INR
    private double amount;

    // Payment channel method: "CARD", "UPI", "NET_BANKING"
    private String method;

    // Payment status: "SUCCESS", "PENDING", "FAILED", "REFUNDED" (FR10)
    private String status;

    /**
     * Default no-argument constructor.
     * WHAT IT DOES: Creates empty Payment object.
     * WHY IT IS NEEDED: Required by JPA specification.
     */
    public Payment() {
    }

    /**
     * Parameterized constructor.
     * WHAT IT DOES: Initializes common payment fields.
     * WHY IT IS NEEDED: Facilitates subclass constructor chaining.
     */
    public Payment(Booking booking, double amount, String method, String status) {
        this.booking = booking;
        this.amount = amount;
        this.method = method;
        this.status = status;
    }

    // ------------------------------------------------------------------------
    // UML Operations
    // ------------------------------------------------------------------------

    /**
     * confirmation()
     * WHAT IT DOES: Confirms payment and updates associated booking status to CONFIRMED.
     * WHY IT IS NEEDED: Implements Confirmation() operation from UML diagram.
     */
    public boolean confirmation() {
        if ("SUCCESS".equalsIgnoreCase(this.status)) {
            if (this.booking != null) {
                this.booking.setStatus("CONFIRMED");
            }
            return true;
        }
        return false;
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

    public Booking getBooking() {
        return booking;
    }

    public void setBooking(Booking booking) {
        this.booking = booking;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    // Alias for paymentStatus
    public String getPaymentStatus() {
        return status;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.status = paymentStatus;
    }

    // Transaction reference helper
    public String getTransactionReference() {
        return "TXN-" + (this.id != null ? this.id : "0");
    }
}
