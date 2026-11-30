package com.moviebooking.model;

// ============================================================================
// FR number(s) implemented here: FR7 (Payment - Card Option)
// Description: CardPayment entity subclassing Payment as defined in the UML Class Diagram.
// ============================================================================

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.moviebooking.util.SecurityUtils;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/*
 * ============================================================================
 * UML CLASS DIAGRAM MAPPING:
 * +-------------------------------------------------------------------------+
 * |                     CARD (Subclass of PAYMENT)                          |
 * +-------------------------------------------------------------------------+
 * | + Name / cardHolderName: String                                         |
 * | + Card Number / cardNumber: String                                      |
 * | + expiryDate: String                                                    |
 * | + CVV / cvv: String                                                     |
 * +-------------------------------------------------------------------------+
 * ============================================================================
 */
@Entity
@DiscriminatorValue("CARD")
public class CardPayment extends Payment {

    // Cardholder name (matches UML Name: String)
    private String cardHolderName;

    // Card number (matches UML Card Number)
    private String cardNumber;

    // Expiry date (MM/YY)
    private String expiryDate;

    // CVV security code (matches UML CVV: Int)
    private String cvv;

    public CardPayment() {
        super();
    }

    public CardPayment(Booking booking, double amount, String status,
                       String cardHolderName, String cardNumber, String expiryDate, String cvv) {
        super(booking, amount, "CARD", status);
        this.cardHolderName = cardHolderName;
        // Strict NFR1: Guarantee full card number is never stored in DB
        this.cardNumber = SecurityUtils.maskCardNumber(cardNumber);
        this.expiryDate = expiryDate;
        // Strict NFR1: CVV is never stored raw
        this.cvv = SecurityUtils.maskCvv(cvv);
    }

    // ------------------------------------------------------------------------
    // Standard Getters and Setters (Plain Java, No Lombok)
    // ------------------------------------------------------------------------

    public String getCardHolderName() {
        return cardHolderName;
    }

    public void setCardHolderName(String cardHolderName) {
        this.cardHolderName = cardHolderName;
    }

    // Alias for name
    public String getName() {
        return cardHolderName;
    }

    public void setName(String name) {
        this.cardHolderName = name;
    }

    public String getCardNumber() {
        return cardNumber;
    }

    public void setCardNumber(String cardNumber) {
        this.cardNumber = SecurityUtils.maskCardNumber(cardNumber);
    }

    public String getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(String expiryDate) {
        this.expiryDate = expiryDate;
    }

    @JsonIgnore
    public String getCvv() {
        return cvv;
    }

    public void setCvv(String cvv) {
        this.cvv = SecurityUtils.maskCvv(cvv);
    }
}
