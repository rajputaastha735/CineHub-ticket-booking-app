package com.moviebooking.model;

// ============================================================================
// FR number(s) implemented here: Cinema Refreshments (Concessions)
// Description: RefreshmentCart entity representing food and drink selections
//              as defined in the UML Class Diagram (REFRESHMENT CART).
// ============================================================================

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/*
 * ============================================================================
 * UML CLASS DIAGRAM MAPPING:
 * +-------------------------------------------------------------------------+
 * |                            REFRESHMENT CART                             |
 * +-------------------------------------------------------------------------+
 * | + id: Long                                                              |
 * | + Cart_ID / cartId: String                                              |
 * | + booking: Booking (Many-to-One association)                            |
 * | + Seat_Number / seatNumber: String                                      |
 * | + Total_Amount / totalAmount: double                                    |
 * | + itemsSummary: String                                                  |
 * +-------------------------------------------------------------------------+
 * | + Add_Items(itemPrice): void                                            |
 * | + Delete_Items(itemPrice): void                                         |
 * +-------------------------------------------------------------------------+
 * Associations:
 *  - 1 RefreshmentCart ---> 1 Booking (Attached to seat order)
 *  - 1 RefreshmentCart o---> N Products (Aggregation of snacks)
 * ============================================================================
 */
@Entity
@Table(name = "refreshment_carts")
public class RefreshmentCart {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Readable Cart Identifier (matches UML Cart_ID)
    private String cartId;

    // Associated booking
    @ManyToOne
    @JoinColumn(name = "booking_id")
    private Booking booking;

    // Delivery seat identifier (matches UML Seat_Number)
    private String seatNumber;

    // Total snacks cost in INR (matches UML Total_Amount)
    private double totalAmount;

    // Order items summary description
    private String itemsSummary;

    public RefreshmentCart() {
    }

    public RefreshmentCart(String cartId, Booking booking, String seatNumber, double totalAmount, String itemsSummary) {
        this.cartId = cartId;
        this.booking = booking;
        this.seatNumber = seatNumber;
        this.totalAmount = totalAmount;
        this.itemsSummary = itemsSummary;
    }

    // ------------------------------------------------------------------------
    // UML Operations
    // ------------------------------------------------------------------------

    /**
     * addItems()
     * WHAT IT DOES: Adds item price to total cart amount.
     * WHY IT IS NEEDED: Implements Add_Items() from UML diagram.
     */
    public void addItems(double itemPrice) {
        this.totalAmount += itemPrice;
    }

    /**
     * deleteItems()
     * WHAT IT DOES: Decrements item price from total cart amount.
     * WHY IT IS NEEDED: Implements Delete_Items() from UML diagram.
     */
    public void deleteItems(double itemPrice) {
        if (this.totalAmount >= itemPrice) {
            this.totalAmount -= itemPrice;
        }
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

    public String getCartId() {
        return cartId;
    }

    public void setCartId(String cartId) {
        this.cartId = cartId;
    }

    public Booking getBooking() {
        return booking;
    }

    public void setBooking(Booking booking) {
        this.booking = booking;
    }

    public String getSeatNumber() {
        return seatNumber;
    }

    public void setSeatNumber(String seatNumber) {
        this.seatNumber = seatNumber;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(double totalAmount) {
        this.totalAmount = totalAmount;
    }

    public String getItemsSummary() {
        return itemsSummary;
    }

    public void setItemsSummary(String itemsSummary) {
        this.itemsSummary = itemsSummary;
    }
}
