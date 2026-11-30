package com.moviebooking.repository;

// ============================================================================
// FR number(s) implemented here: FR12 (Movie Ratings & Reviews)
// Description: ReviewRepository providing JPA database queries for customer movie reviews.
// ============================================================================

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.moviebooking.model.Review;

/**
 * ReviewRepository
 * 
 * WHAT IT DOES:
 * Data access layer for customer ratings and reviews.
 * 
 * WHY IT IS NEEDED:
 * Query customer reviews by movie ID, newest first (FR12), and check for duplicate submissions
 * ("one review per user per movie").
 */
@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {

    /**
     * findByMovieIdOrderByIdDesc()
     * WHAT IT DOES: Returns all reviews for a movie, latest on top.
     * WHY IT IS NEEDED: Displays reviews on movie.html (FR12).
     */
    List<Review> findByMovieIdOrderByIdDesc(Long movieId);

    /**
     * findByMovieId()
     * WHAT IT DOES: Returns all reviews for average score recalculation.
     */
    List<Review> findByMovieId(Long movieId);

    /**
     * findByCustomerIdAndMovieId()
     * WHAT IT DOES: Finds existing review submitted by a specific user for a movie.
     * WHY IT IS NEEDED: Enforces "one review per user per movie" (FR12).
     */
    Optional<Review> findByCustomerIdAndMovieId(Long customerId, Long movieId);

    /**
     * existsByCustomerIdAndMovieId()
     * WHAT IT DOES: Checks if user already reviewed this movie.
     */
    boolean existsByCustomerIdAndMovieId(Long customerId, Long movieId);
}
