package com.moviebooking.controller;

// ============================================================================
// FR number(s) implemented here: FR4 (Movie Search & Browse), FR8 (2D/3D), FR11 (Language)
// Description: MovieController REST API for movie catalogue browsing and keyword/genre search.
// ============================================================================

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.moviebooking.model.Movie;
import com.moviebooking.model.Review;
import com.moviebooking.service.MovieService;
import com.moviebooking.service.ReviewService;

/**
 * MovieController
 * 
 * WHAT IT DOES:
 * Exposes REST API endpoints for:
 *  - GET /api/movies           : Returns all movies (supports scrolling catalog).
 *  - GET /api/movies/search?q= : Searches movies by name or genre case-insensitively.
 *  - GET /api/movies/{id}      : Returns single movie details.
 *  - GET /api/movies/{id}/reviews : Returns community ratings & reviews (FR12).
 * 
 * WHY IT IS NEEDED:
 * Fulfills Functional Requirement FR4 & FR12:
 * "Backend: MovieController GET /api/movies (all movies) and
 * GET /api/movies/search?q=... and GET /api/movies/{id}/reviews."
 */
@RestController
@RequestMapping("/api/movies")
@CrossOrigin(origins = "*")
public class MovieController {

    private final MovieService movieService;
    private final ReviewService reviewService;

    public MovieController(MovieService movieService, ReviewService reviewService) {
        this.movieService = movieService;
        this.reviewService = reviewService;
    }

    /**
     * getAllMovies()
     * 
     * WHAT IT DOES:
     * Returns all movies, with optional query, language, and format filters.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR4 requirement: "MovieController GET /api/movies (all movies)".
     * HTTP: GET /api/movies
     */
    @GetMapping
    public ResponseEntity<List<Movie>> getAllMovies(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) String format) {

        // If no filter parameters are supplied, return all movies directly
        if ((query == null || query.trim().isEmpty()) &&
            (language == null || language.trim().isEmpty() || language.equalsIgnoreCase("ALL")) &&
            (format == null || format.trim().isEmpty() || format.equalsIgnoreCase("ALL"))) {
            return ResponseEntity.ok(movieService.getAllMovies());
        }

        // Otherwise filter using composite search
        return ResponseEntity.ok(movieService.searchMovies(query, language, format));
    }

    /**
     * searchMovies()
     * 
     * WHAT IT DOES:
     * Searches movies matching either the movie title or genre case-insensitively.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR4 requirement:
     * "GET /api/movies/search?q=... (match movie name or genre, case-insensitive)."
     * HTTP: GET /api/movies/search?q=Action
     * 
     * @param q Search keyword (name or genre)
     * @param query Optional alias for q
     * @return List of matching movies
     */
    @GetMapping("/search")
    public ResponseEntity<List<Movie>> searchMovies(
            @RequestParam(required = false, name = "q") String q,
            @RequestParam(required = false, name = "query") String query) {

        String searchTerm = (q != null && !q.trim().isEmpty()) ? q : query;
        List<Movie> results = movieService.searchMoviesByNameOrGenre(searchTerm);
        return ResponseEntity.ok(results);
    }

    /**
     * getMovieById()
     * 
     * WHAT IT DOES:
     * Returns movie details by ID.
     * HTTP: GET /api/movies/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<Movie> getMovieById(@PathVariable Long id) {
        Movie movie = movieService.getMovieById(id);
        if (movie != null) {
            return ResponseEntity.ok(movie);
        }
        return ResponseEntity.notFound().build();
    }

    /**
     * getMovieReviews()
     * HTTP: GET /api/movies/{id}/reviews
     * 
     * WHAT IT DOES:
     * Returns all customer ratings and reviews for a specific movie.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR12 requirement: "and GET /api/movies/{id}/reviews".
     */
    @GetMapping("/{id}/reviews")
    public ResponseEntity<List<Review>> getMovieReviews(@PathVariable Long id) {
        return ResponseEntity.ok(reviewService.getReviewsByMovie(id));
    }
}
