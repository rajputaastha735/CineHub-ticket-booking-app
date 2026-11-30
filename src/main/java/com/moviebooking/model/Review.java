package com.moviebooking.model;

// ============================================================================
// FR number(s) implemented here: FR12 (Movie Ratings & Reviews)
// Description: Review entity storing customer feedback, numerical star rating
//              (1-5), comments (max 300 chars), and verified attendee indicator.
// ============================================================================

import jakarta.persistence.Column;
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
 * |                                  REVIEW                                 |
 * +-------------------------------------------------------------------------+
 * | + id: Long                                                              |
 * | + customer: Customer (Many-to-One association)                          |
 * | + movie: Movie (Many-to-One association)                                |
 * | + stars: int (1 to 5 numerical star rating)                             |
 * | + comment: String (User feedback comments, max 300 chars)               |
 * | + reviewDate: String (Date of submission, e.g. YYYY-MM-DD)              |
 * | + verifiedBooking: boolean (Optional FR12: verified attendee badge)     |
 * +-------------------------------------------------------------------------+
 * Associations:
 *  - N (Many) Reviews ---> 1 Movie    (Movie holds community ratings)
 *  - N (Many) Reviews ---> 1 Customer (Customer authors reviews)
 * ============================================================================
 */
@Entity
@Table(name = "reviews")
public class Review {

    // Primary key identifier
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Customer who wrote the review (Many-to-One)
    @ManyToOne
    @JoinColumn(name = "customer_id")
    private Customer customer;

    // Movie being reviewed (Many-to-One)
    @ManyToOne
    @JoinColumn(name = "movie_id", nullable = false)
    private Movie movie;

    // Numerical star rating (1 to 5 stars)
    private int stars;

    // User review commentary / feedback (FR12 constraint: max 300 chars)
    @Column(length = 300)
    private String comment;

    // Submission date (YYYY-MM-DD)
    private String reviewDate;

    // Optional FR12: True if the reviewing user has a confirmed booking for this movie
    @Column(name = "verified_booking")
    private boolean verifiedBooking = false;

    public Review() {
    }

    public Review(Customer customer, Movie movie, int stars, String comment, String reviewDate) {
        this.customer = customer;
        this.movie = movie;
        this.stars = stars;
        this.comment = comment;
        this.reviewDate = reviewDate;
        this.verifiedBooking = false;
    }

    public Review(Customer customer, Movie movie, int stars, String comment, String reviewDate, boolean verifiedBooking) {
        this.customer = customer;
        this.movie = movie;
        this.stars = stars;
        this.comment = comment;
        this.reviewDate = reviewDate;
        this.verifiedBooking = verifiedBooking;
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

    public Customer getCustomer() {
        return customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public Movie getMovie() {
        return movie;
    }

    public void setMovie(Movie movie) {
        this.movie = movie;
    }

    public int getStars() {
        return stars;
    }

    public void setStars(int stars) {
        this.stars = stars;
    }

    // Alias for rating
    public int getRating() {
        return stars;
    }

    public void setRating(int rating) {
        this.stars = rating;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    // Alias for reviewText
    public String getReviewText() {
        return comment;
    }

    public void setReviewText(String reviewText) {
        this.comment = reviewText;
    }

    public String getReviewDate() {
        return reviewDate;
    }

    public void setReviewDate(String reviewDate) {
        this.reviewDate = reviewDate;
    }

    public boolean isVerifiedBooking() {
        return verifiedBooking;
    }

    public void setVerifiedBooking(boolean verifiedBooking) {
        this.verifiedBooking = verifiedBooking;
    }

    // Display reviewer name helper
    public String getCustomerName() {
        return this.customer != null ? this.customer.getName() : "Verified Moviegoer";
    }
}
