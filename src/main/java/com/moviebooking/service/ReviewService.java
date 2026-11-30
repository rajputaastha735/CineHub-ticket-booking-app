package com.moviebooking.service;

// ============================================================================
// FR number(s) implemented here: FR12 (Movie Ratings & Reviews)
// Description: ReviewService managing customer feedback validation, duplicate check
//              (one review per user per movie), stars (1-5), comment max 300 chars,
//              optional verified booking enforcement, and movie rating recalculation.
// ============================================================================

/*
 * ============================================================================
 * HOW FR12 (RATINGS & REVIEWS) WORKS (BEGINNER'S GUIDE / VIVA):
 * ----------------------------------------------------------------------------
 * 1. LOGGED-IN USERS ONLY:
 *    - Reviews cannot be submitted anonymously. The backend validates that customerId
 *      corresponds to an active customer record in CustomerRepository.
 * 
 * 2. ONE REVIEW PER USER PER MOVIE:
 *    - To prevent review bombing or artificial inflation, ReviewRepository queries
 *      existsByCustomerIdAndMovieId(customerId, movieId).
 *    - Duplicate attempts are rejected with HTTP 400 Bad Request.
 * 
 * 3. STRICT RATING & COMMENT CONSTRAINTS:
 *    - Stars: Must be an integer between 1 and 5.
 *    - Comments: Cannot exceed 300 characters to keep reviews concise and readable.
 * 
 * 4. OPTIONAL VERIFIED ATTENDEE POLICY:
 *    - The service queries BookingRepository to check if the user has a CONFIRMED
 *      booking for that movie (b.getShow().getMovie().getId() == movieId).
 *    - If verified, the review receives a visible "Verified Attendee" badge.
 *    - When booking enforcement is enabled, users without bookings are blocked.
 * 
 * 5. AVERAGE RATING RECALCULATION (via MovieService):
 *    - Whenever a review is submitted, MovieService.recalculateMovieRating(movieId)
 *      computes the arithmetic mean of all ratings:
 *        newRating = Math.round((sum(stars) / totalReviews) * 10.0) / 10.0;
 *      and updates the Movie entity in the database.
 * ============================================================================
 */

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

import com.moviebooking.model.Booking;
import com.moviebooking.model.Customer;
import com.moviebooking.model.Movie;
import com.moviebooking.model.Review;
import com.moviebooking.repository.BookingRepository;
import com.moviebooking.repository.CustomerRepository;
import com.moviebooking.repository.MovieRepository;
import com.moviebooking.repository.ReviewRepository;
import com.moviebooking.util.SecurityUtils;

/**
 * ReviewService
 * 
 * WHAT IT DOES:
 * Coordinates review submission, validation constraints (FR12), verified booking checks,
 * and delegates average score recalculation to MovieService.
 * 
 * WHY IT IS NEEDED:
 * Fulfills Functional Requirement FR12:
 * "the user can give ratings and reviews. Backend: ReviewController POST /api/reviews
 * (logged-in users only, one review per user per movie, stars 1-5, comment max 300 chars)
 * and GET /api/movies/{id}/reviews. MovieService recalculates the movie's average rating."
 */
@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final MovieRepository movieRepository;
    private final CustomerRepository customerRepository;
    private final BookingRepository bookingRepository;
    private final MovieService movieService;

    public ReviewService(ReviewRepository reviewRepository,
                         MovieRepository movieRepository,
                         CustomerRepository customerRepository,
                         BookingRepository bookingRepository,
                         MovieService movieService) {
        this.reviewRepository = reviewRepository;
        this.movieRepository = movieRepository;
        this.customerRepository = customerRepository;
        this.bookingRepository = bookingRepository;
        this.movieService = movieService;
    }

    /**
     * getReviewsByMovie()
     * 
     * WHAT IT DOES:
     * Returns all reviews for a movie, newest first.
     * 
     * @param movieId Primary key of movie
     * @return List of Review entities
     */
    public List<Review> getReviewsByMovie(Long movieId) {
        return reviewRepository.findByMovieIdOrderByIdDesc(movieId);
    }

    /**
     * hasCustomerBookedMovie()
     * 
     * WHAT IT DOES:
     * Checks if the customer has at least one CONFIRMED booking for any show of the movie.
     * 
     * WHY IT IS NEEDED:
     * Fulfills optional FR12 requirement: "only users who booked that movie can review it".
     * 
     * @param customerId Primary key of customer
     * @param movieId Primary key of movie
     * @return true if user has a confirmed ticket for this movie, false otherwise
     */
    public boolean hasCustomerBookedMovie(Long customerId, Long movieId) {
        if (customerId == null || movieId == null) {
            return false;
        }

        List<Booking> customerBookings = bookingRepository.findByCustomerIdOrderByIdDesc(customerId);
        for (Booking b : customerBookings) {
            if ("CONFIRMED".equalsIgnoreCase(b.getStatus()) &&
                b.getShow() != null &&
                b.getShow().getMovie() != null &&
                movieId.equals(b.getShow().getMovie().getId())) {
                return true;
            }
        }
        return false;
    }

    /**
     * addReview()
     * 
     * WHAT IT DOES:
     * 1. Validates logged-in customer exists.
     * 2. Enforces one review per user per movie.
     * 3. Validates star rating (1-5).
     * 4. Validates comment length (max 300 chars).
     * 5. Checks verified attendee status (and enforces booking requirement if requested).
     * 6. Saves Review entity.
     * 7. Calls MovieService.recalculateMovieRating(movieId).
     * 
     * @param movieId Movie ID
     * @param customerId Customer ID
     * @param stars Star rating (1-5)
     * @param comment Review text (max 300 chars)
     * @param enforceBookingOnly If true, blocks users who haven't booked this movie
     * @return Map containing saved review, new movie rating, and feedback message
     */
    public Map<String, Object> addReview(Long movieId, Long customerId, int stars, String comment, boolean enforceBookingOnly) {
        // Validation 1: Logged-in users only
        if (customerId == null) {
            throw new IllegalArgumentException("Authentication required: Please sign in to submit a rating and review.");
        }

        Customer customer = customerRepository.findById(customerId).orElse(null);
        if (customer == null) {
            throw new IllegalArgumentException("Customer account not found with ID: " + customerId);
        }

        // Validation 2: Movie must exist
        Movie movie = movieRepository.findById(movieId).orElse(null);
        if (movie == null) {
            throw new IllegalArgumentException("Movie not found with ID: " + movieId);
        }

        // Validation 3: One review per user per movie
        if (reviewRepository.existsByCustomerIdAndMovieId(customerId, movieId)) {
            throw new IllegalArgumentException("You have already reviewed '" + movie.getMovieName() + "'. Only one review per user per movie is permitted.");
        }

        // Validation 4: Stars between 1 and 5
        if (stars < 1 || stars > 5) {
            throw new IllegalArgumentException("Star rating must be between 1 and 5 (received: " + stars + ").");
        }

        // Validation 5: Comment max 300 characters
        String cleanComment = comment != null ? comment.trim() : "";
        if (cleanComment.length() > 300) {
            throw new IllegalArgumentException("Review comment cannot exceed 300 characters (entered: " + cleanComment.length() + " characters).");
        }

        // NFR1: Sanitize comment against HTML injection (XSS attacks)
        String sanitizedComment = SecurityUtils.sanitizeHtml(cleanComment);
        if (sanitizedComment.length() > 300) {
            sanitizedComment = sanitizedComment.substring(0, 300);
        }

        // Validation 6: Optional booking requirement ("only users who booked that movie can review it")
        boolean hasBooked = hasCustomerBookedMovie(customerId, movieId);
        if (enforceBookingOnly && !hasBooked) {
            throw new IllegalStateException("Verified Attendee Policy: Only customers who have booked tickets for '" + movie.getMovieName() + "' can submit a review.");
        }

        // Save Review
        String today = new SimpleDateFormat("yyyy-MM-dd").format(new Date());
        Review review = new Review(customer, movie, stars, sanitizedComment, today, hasBooked);
        Review saved = reviewRepository.save(review);

        // Recalculate average rating via MovieService
        double updatedAvgRating = movieService.recalculateMovieRating(movieId);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "Review submitted successfully! Thank you for your feedback.");
        response.put("reviewId", saved.getId());
        response.put("stars", saved.getStars());
        response.put("comment", saved.getComment());
        response.put("reviewDate", saved.getReviewDate());
        response.put("customerName", customer.getName());
        response.put("verifiedBooking", hasBooked);
        response.put("newMovieRating", updatedAvgRating);

        return response;
    }
}
