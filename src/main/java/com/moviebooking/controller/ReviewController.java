package com.moviebooking.controller;

// ============================================================================
// FR number(s) implemented here: FR12 (Movie Ratings & Reviews)
// Description: ReviewController REST API accepting movie star ratings & feedback,
//              enforcing one review per user, validating 1-5 stars & max 300 chars,
//              checking booking eligibility, and returning movie reviews.
// ============================================================================

/*
 * ============================================================================
 * HOW FR12 REST API WORKS (VIVA EXPLANATION):
 * ----------------------------------------------------------------------------
 * 1. POST /api/reviews:
 *    - Expects JSON payload: { customerId, movieId, stars, comment, enforceBookingOnly }
 *    - Validates:
 *      (a) Customer logged in
 *      (b) No duplicate review by this customer for this movie
 *      (c) Stars between 1 and 5
 *      (d) Comment length <= 300 characters
 *      (e) Optional: User has confirmed booking for this movie
 *    - Delegates to ReviewService and MovieService to recalculate the movie's rating.
 * 
 * 2. GET /api/movies/{id}/reviews (and GET /api/reviews/movie/{movieId}):
 *    - Returns all community reviews for that movie, latest first.
 * ============================================================================
 */

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.moviebooking.model.Review;
import com.moviebooking.service.ReviewService;

/**
 * ReviewController
 * 
 * WHAT IT DOES:
 * Exposes REST endpoints for movie rating and review submissions.
 * 
 * WHY IT IS NEEDED:
 * Fulfills FR12 prompt specification:
 * "Backend: ReviewController POST /api/reviews (logged-in users only, one review
 * per user per movie, stars 1-5, comment max 300 chars) and GET /api/movies/{id}/reviews."
 */
@RestController
@RequestMapping("/api/reviews")
@CrossOrigin(origins = "*")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    /**
     * addReview()
     * HTTP: POST /api/reviews
     * 
     * WHAT IT DOES:
     * Accepts a customer review, validates constraints, and recalculates movie rating.
     * 
     * @param body JSON map containing movieId, customerId, stars, comment, enforceBookingOnly
     * @return 200 OK on success, or 400 Bad Request on validation failure
     */
    @PostMapping
    public ResponseEntity<Map<String, Object>> addReview(@RequestBody Map<String, Object> body) {
        try {
            if (body == null || body.isEmpty()) {
                throw new IllegalArgumentException("Review payload cannot be empty.");
            }

            if (body.get("movieId") == null) {
                throw new IllegalArgumentException("Movie ID is required.");
            }
            Long movieId = Long.valueOf(body.get("movieId").toString());

            Long customerId = null;
            if (body.get("customerId") != null && !body.get("customerId").toString().trim().isEmpty()) {
                customerId = Long.valueOf(body.get("customerId").toString().trim());
            }

            // Extract stars (supports "stars" or "rating")
            int stars = 5;
            if (body.get("stars") != null) {
                stars = Integer.parseInt(body.get("stars").toString().trim());
            } else if (body.get("rating") != null) {
                stars = Integer.parseInt(body.get("rating").toString().trim());
            }

            // Extract comment (supports "comment" or "reviewText")
            String comment = "";
            if (body.get("comment") != null) {
                comment = body.get("comment").toString();
            } else if (body.get("reviewText") != null) {
                comment = body.get("reviewText").toString();
            }

            // Optional booking requirement
            boolean enforceBookingOnly = false;
            if (body.get("enforceBookingOnly") != null) {
                enforceBookingOnly = Boolean.parseBoolean(body.get("enforceBookingOnly").toString().trim());
            } else if (body.get("requireBooking") != null) {
                enforceBookingOnly = Boolean.parseBoolean(body.get("requireBooking").toString().trim());
            }

            Map<String, Object> result = reviewService.addReview(movieId, customerId, stars, comment, enforceBookingOnly);
            return ResponseEntity.ok(result);

        } catch (IllegalArgumentException | IllegalStateException e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "An unexpected error occurred: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * getReviewsByMovie()
     * HTTP: GET /api/reviews/movie/{movieId}
     */
    @GetMapping("/movie/{movieId}")
    public ResponseEntity<List<Review>> getReviewsByMovie(@PathVariable Long movieId) {
        return ResponseEntity.ok(reviewService.getReviewsByMovie(movieId));
    }

    /**
     * checkEligibility()
     * HTTP: GET /api/reviews/eligibility?customerId=...&movieId=...
     * 
     * WHAT IT DOES:
     * Helper for the UI to determine if a customer has already reviewed this movie
     * and whether they have booked tickets (for Verified Attendee status).
     */
    @GetMapping("/eligibility")
    public ResponseEntity<Map<String, Object>> checkEligibility(
            @RequestParam(required = false) Long customerId,
            @RequestParam Long movieId) {
        Map<String, Object> response = new HashMap<>();
        boolean hasBooked = false;
        boolean alreadyReviewed = false;

        if (customerId != null) {
            hasBooked = reviewService.hasCustomerBookedMovie(customerId, movieId);
            // Check if already reviewed
            List<Review> reviews = reviewService.getReviewsByMovie(movieId);
            for (Review r : reviews) {
                if (r.getCustomer() != null && customerId.equals(r.getCustomer().getId())) {
                    alreadyReviewed = true;
                    break;
                }
            }
        }

        response.put("customerId", customerId);
        response.put("movieId", movieId);
        response.put("hasBooked", hasBooked);
        response.put("alreadyReviewed", alreadyReviewed);
        response.put("canReview", customerId != null && !alreadyReviewed);

        return ResponseEntity.ok(response);
    }
}
