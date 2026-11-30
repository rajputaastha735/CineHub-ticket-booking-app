package com.moviebooking.model;

// ============================================================================
// FR number(s) implemented here: FR5 (Seats), FR6 (Timing), FR9 (Ticket Delivery/Print)
// Description: Ticket entity representing an admission pass generated for a booking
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
 * |                                  TICKET                                 |
 * +-------------------------------------------------------------------------+
 * | + id: Long                                                              |
 * | + ticketNumber: String (e.g. "TKT-1001-A1")                             |
 * | + booking: Booking (Many-to-One association)                            |
 * | + movieName: String (Movie_Name)                                        |
 * | + seatNumbers: String (Seat_Number)                                     |
 * | + timing: String (Timing)                                               |
 * | + price: double (Price)                                                 |
 * | + status: String ("ACTIVE", "CANCELLED")                                |
 * +-------------------------------------------------------------------------+
 * | + Entry(): boolean                                                      |
 * +-------------------------------------------------------------------------+
 * Associations:
 *  - N (Many) Tickets ---> 1 Booking (A booking can have multiple seat tickets)
 * ============================================================================
 */
@Entity
@Table(name = "tickets")
public class Ticket {

    // Primary key identifier
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Readable ticket code (e.g. "TKT-1-A1")
    private String ticketNumber;

    // Associated booking
    @ManyToOne
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    // Film title (matches UML Movie_Name)
    private String movieName;

    // Seat number code(s) (matches UML Seat_Number e.g. "A1")
    private String seatNumbers;

    // Show timing representation (matches UML Timing e.g. "06:30 PM")
    private String timing;

    // Ticket admission price in INR (matches UML Price)
    private double price;

    // Ticket admission status: "ACTIVE" or "CANCELLED"
    private String status;

    public Ticket() {
    }

    public Ticket(Booking booking, String movieName, String seatNumbers, String timing, double price, String status) {
        this.booking = booking;
        this.movieName = movieName;
        this.seatNumbers = seatNumbers;
        this.timing = timing;
        this.price = price;
        this.status = status;
        this.ticketNumber = "TKT-" + (booking != null ? booking.getId() : "0") + "-" + seatNumbers;
    }

    public Ticket(String ticketNumber, Booking booking, String movieName, String seatNumbers, String timing, double price, String status) {
        this.ticketNumber = ticketNumber;
        this.booking = booking;
        this.movieName = movieName;
        this.seatNumbers = seatNumbers;
        this.timing = timing;
        this.price = price;
        this.status = status;
    }

    // ------------------------------------------------------------------------
    // UML Operations
    // ------------------------------------------------------------------------

    /**
     * entry()
     * WHAT IT DOES: Validates that ticket is in ACTIVE status and booking is confirmed.
     * WHY IT IS NEEDED: Implements Entry() operation from the UML diagram.
     */
    public boolean entry() {
        return "ACTIVE".equalsIgnoreCase(this.status) &&
               this.booking != null &&
               "CONFIRMED".equalsIgnoreCase(this.booking.getStatus());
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

    public String getTicketNumber() {
        if (ticketNumber == null && id != null) {
            return "TKT-" + id + "-" + (seatNumbers != null ? seatNumbers : "1");
        }
        return ticketNumber;
    }

    public void setTicketNumber(String ticketNumber) {
        this.ticketNumber = ticketNumber;
    }

    public Booking getBooking() {
        return booking;
    }

    public void setBooking(Booking booking) {
        this.booking = booking;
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

    public String getSeatNumber() {
        return seatNumbers;
    }

    public void setSeatNumber(String seatNumber) {
        this.seatNumbers = seatNumber;
    }

    public String getTiming() {
        return timing;
    }

    public void setTiming(String timing) {
        this.timing = timing;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getScreenName() {
        return this.booking != null && this.booking.getShow() != null ? this.booking.getShow().getScreenName() : "Screen 1";
    }

    public String getTheatreName() {
        return this.booking != null && this.booking.getShow() != null && this.booking.getShow().getTheatre() != null
                ? this.booking.getShow().getTheatre().getName() : "Cinema Theatre";
    }

    public String getFormatType() {
        return this.booking != null && this.booking.getShow() != null ? this.booking.getShow().getFormat() : "2D";
    }
}
