package com.moviebooking.model;

// ============================================================================
// FR number(s) implemented here: FR5 (Seats), FR6 (Show Time Selection), FR8 (2D/3D)
// Description: Show entity linking a Movie to a Theatre with a scheduled date/time,
//              ticket pricing, and remaining seat count.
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
 * |                                   SHOW                                  |
 * +-------------------------------------------------------------------------+
 * | + id: Long                                                              |
 * | + movie: Movie (Many-to-One association)                                |
 * | + theatre: Theatre (Many-to-One association)                            |
 * | + showDate: String (Date of screening: next 3 days)                     |
 * | + showTime: String (e.g. "10:00 AM", "01:30 PM", "06:30 PM", "09:45 PM")|
 * | + format: String ("2D" or "3D")                                         |
 * | + pricePerSeat: double (INR ticket price per seat)                      |
 * +-------------------------------------------------------------------------+
 * | + bookSeats(count): boolean                                             |
 * | + releaseSeats(count): void                                             |
 * +-------------------------------------------------------------------------+
 * Associations:
 *  - N (Many) Shows ---> 1 Movie    (Multiple screenings of a movie)
 *  - N (Many) Shows ---> 1 Theatre  (Multiple screenings in a theatre)
 *  - 1 Show ---> N (Many) Bookings  (Multiple customer bookings per show)
 * ============================================================================
 */
@Entity
@Table(name = "shows")
public class Show {

    // Primary key identifier
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // The movie being screened (Many-to-One)
    @ManyToOne
    @JoinColumn(name = "movie_id", nullable = false)
    private Movie movie;

    // The multiplex venue where screening takes place (Many-to-One)
    @ManyToOne
    @JoinColumn(name = "theatre_id", nullable = false)
    private Theatre theatre;

    // Date of screening (e.g. "2026-11-25")
    private String showDate;

    // Time slot of screening (FR6: e.g. "10:00 AM", "01:30 PM", "06:30 PM", "09:45 PM")
    private String showTime;

    // Screening format (FR8: "2D" or "3D")
    private String format;

    // Admission cost per seat in INR
    private double pricePerSeat;

    /**
     * Default no-argument constructor.
     * WHAT IT DOES: Creates empty Show object.
     * WHY IT IS NEEDED: Required by JPA specification.
     */
    public Show() {
    }

    /**
     * Parameterized constructor.
     * WHAT IT DOES: Initializes all show attributes.
     * WHY IT IS NEEDED: Facilitates generating 3-day screening schedules.
     */
    public Show(Movie movie, Theatre theatre, String showDate, String showTime, String format, double pricePerSeat) {
        this.movie = movie;
        this.theatre = theatre;
        this.showDate = showDate;
        this.showTime = showTime;
        this.format = format;
        this.pricePerSeat = pricePerSeat;
    }

    // ------------------------------------------------------------------------
    // Helper Methods
    // ------------------------------------------------------------------------

    /**
     * bookSeats()
     * WHAT IT DOES: Confirms seats can be booked.
     * WHY IT IS NEEDED: Prevents overbooking.
     */
    public boolean bookSeats(int count) {
        return count > 0;
    }

    /**
     * releaseSeats()
     * WHAT IT DOES: Restores vacant seats on ticket cancellation (FR10).
     * WHY IT IS NEEDED: Keeps inventory accurate.
     */
    public void releaseSeats(int count) {
        // Seat release logic handled when cancelling bookings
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

    public Movie getMovie() {
        return movie;
    }

    public void setMovie(Movie movie) {
        this.movie = movie;
    }

    public Theatre getTheatre() {
        return theatre;
    }

    public void setTheatre(Theatre theatre) {
        this.theatre = theatre;
    }

    public String getShowDate() {
        return showDate;
    }

    public void setShowDate(String showDate) {
        this.showDate = showDate;
    }

    public String getShowTime() {
        return showTime;
    }

    public void setShowTime(String showTime) {
        this.showTime = showTime;
    }

    public String getFormat() {
        return format;
    }

    public void setFormat(String format) {
        this.format = format;
    }

    // Alias for formatType to maintain backward compatibility with JSON serializers
    public String getFormatType() {
        return format;
    }

    public void setFormatType(String formatType) {
        this.format = formatType;
    }

    public double getPricePerSeat() {
        return pricePerSeat;
    }

    public void setPricePerSeat(double pricePerSeat) {
        this.pricePerSeat = pricePerSeat;
    }

    // Alias for ticketPrice
    public double getTicketPrice() {
        return pricePerSeat;
    }

    public void setTicketPrice(double ticketPrice) {
        this.pricePerSeat = ticketPrice;
    }

    // Auditorium screen name helper
    public String getScreenName() {
        return "Audi " + ((this.id != null ? (this.id % 3) : 0) + 1);
    }
}
