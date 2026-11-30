package com.moviebooking.model;

// ============================================================================
// FR number(s) implemented here: FR7 (Payment - Net Banking Option)
// Description: NetBankingPayment entity subclassing Payment as defined in the UML Class Diagram.
// ============================================================================

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/*
 * ============================================================================
 * UML CLASS DIAGRAM MAPPING:
 * +-------------------------------------------------------------------------+
 * |                 NET BANKING (Subclass of PAYMENT)                       |
 * +-------------------------------------------------------------------------+
 * | + bankName: String                                                      |
 * | + accountHolderName: String                                             |
 * +-------------------------------------------------------------------------+
 * ============================================================================
 */
@Entity
@DiscriminatorValue("NET_BANKING")
public class NetBankingPayment extends Payment {

    // Bank institution name (e.g. State Bank of India, HDFC Bank)
    private String bankName;

    // Bank account holder name
    private String accountHolderName;

    public NetBankingPayment() {
        super();
    }

    public NetBankingPayment(Booking booking, double amount, String status, String bankName, String accountHolderName) {
        super(booking, amount, "NET_BANKING", status);
        this.bankName = bankName;
        this.accountHolderName = accountHolderName;
    }

    // ------------------------------------------------------------------------
    // Standard Getters and Setters (Plain Java, No Lombok)
    // ------------------------------------------------------------------------

    public String getBankName() {
        return bankName;
    }

    public void setBankName(String bankName) {
        this.bankName = bankName;
    }

    public String getAccountHolderName() {
        return accountHolderName;
    }

    public void setAccountHolderName(String accountHolderName) {
        this.accountHolderName = accountHolderName;
    }
}
