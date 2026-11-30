package com.moviebooking.model;

// ============================================================================
// FR number(s) implemented here: FR7 (Payment - UPI Option)
// Description: UpiPayment entity subclassing Payment as defined in the UML Class Diagram.
// ============================================================================

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/*
 * ============================================================================
 * UML CLASS DIAGRAM MAPPING:
 * +-------------------------------------------------------------------------+
 * |                     UPI (Subclass of PAYMENT)                           |
 * +-------------------------------------------------------------------------+
 * | + UPI_ID / upiId: String                                                |
 * +-------------------------------------------------------------------------+
 * ============================================================================
 */
@Entity
@DiscriminatorValue("UPI")
public class UpiPayment extends Payment {

    // UPI Virtual Payment Address (matches UML UPI_ID: String)
    private String upiId;

    public UpiPayment() {
        super();
    }

    public UpiPayment(Booking booking, double amount, String status, String upiId) {
        super(booking, amount, "UPI", status);
        this.upiId = upiId;
    }

    // ------------------------------------------------------------------------
    // Standard Getters and Setters (Plain Java, No Lombok)
    // ------------------------------------------------------------------------

    public String getUpiId() {
        return upiId;
    }

    public void setUpiId(String upiId) {
        this.upiId = upiId;
    }
}
