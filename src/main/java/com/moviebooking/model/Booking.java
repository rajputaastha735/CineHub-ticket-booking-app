package com.moviebooking.model;

// ============================================================================
// FR number(s) implemented here: FR5 (Seats), FR6 (Show Time), FR7 (Payment), FR10 (Cancellation)
// Description: Booking entity representing a customer's reservation for a movie show
//              as defined in the UML Class Diagram.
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
 * |                                 BOOKING                                 |
 * +-------------------------------------------------------------------------+
 * | + id: Long                                                              |
 * | + bookingNumber: String (e.g. "BK-1001")                                |
 * | + customer: Customer (Many-to-One association)                          |
 * | + show: Show (Many-to-One association)                                  |
 * | + seatNumbers: String (comma-separated, e.g. "A1, A2")                  |
 * | + status: String ("CONFIRMED", "CANCELLED")                             |
 * | + bookingTime: String (Timestamp of creation)                           |
 * | + totalAmount: double                                                   |
 * +-------------------------------------------------------------------------+
 * Associations:
 *  - N (Many) Bookings ---> 1 Customer  (Customer places bookings)
 *  - N (Many) Bookings ---> 1 Show      (Bookings made for a scheduled show)
 *  - 1 Booking ---> N (Many) Tickets    (Admission tickets generated)
 *  - 1 Booking ---> 1 Payment           (Payment settled for booking)
 * ============================================================================
 */
@Entity
@Table(name = "bookings")
public class Booking {

    // Primary key identifier
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Readable booking reference code
    private String bookingNumber;

    // Customer who placed this booking
    @ManyToOne
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    // The scheduled show booked
    @ManyToOne
    @JoinColumn(name = "show_id", nullable = false)
    private Show show;

    // Comma-separated chosen seat identifiers
    private String seatNumbers;

    // Booking lifecycle status: "CONFIRMED" or "CANCELLED" (FR10)
    private String status;

    // Timestamp when booking was created
    private String bookingTime;

    // Total cost paid in INR
    private double totalAmount;

    public Booking() {
    }

    public Booking(Customer customer, Show show, String seatNumbers, String status, String bookingTime, double totalAmount) {
        this.customer = customer;
        this.show = show;
        this.seatNumbers = seatNumbers;
        this.status = status;
        this.bookingTime = bookingTime;
        this.totalAmount = totalAmount;
        this.bookingNumber = "BK-" + (System.currentTimeMillis() % 1000000);
    }

    public Booking(String bookingNumber, Customer customer, Show show, String seatNumbers, String status, String bookingTime, double totalAmount) {
        this.bookingNumber = bookingNumber;
        this.customer = customer;
        this.show = show;
        this.seatNumbers = seatNumbers;
        this.status = status;
        this.bookingTime = bookingTime;
        this.totalAmount = totalAmount;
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

    public String getBookingNumber() {
        if (bookingNumber == null && id != null) {
            return "BK-" + id;
        }
        return bookingNumber;
    }

    public void setBookingNumber(String bookingNumber) {
        this.bookingNumber = bookingNumber;
    }

    public Customer getCustomer() {
        return customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public Show getShow() {
        return show;
    }

    public void setShow(Show show) {
        this.show = show;
    }

    public String getSeatNumbers() {
        return seatNumbers;
    }

    public void setSeatNumbers(String seatNumbers) {
        this.seatNumbers = seatNumbers;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getBookingTime() {
        return bookingTime;
    }

    public void setBookingTime(String bookingTime) {
        this.bookingTime = bookingTime;
    }

    public String getBookingDate() {
        return bookingTime;
    }

    public void setBookingDate(String bookingDate) {
        this.bookingTime = bookingDate;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(double totalAmount) {
        this.totalAmount = totalAmount;
    }

    public String getMovie() {
        return this.show != null && this.show.getMovie() != null ? this.show.getMovie().getMovieName() : "";
    }

    public int getSeats() {
        if (this.seatNumbers == null || this.seatNumbers.trim().isEmpty()) {
            return 0;
        }
        return this.seatNumbers.split(",").length;
    }
}
