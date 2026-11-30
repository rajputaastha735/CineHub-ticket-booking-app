package com.moviebooking.repository;

// ============================================================================
// FR number(s) implemented here: FR4 (Movie Search/Browse), FR8 (2D/3D), FR11 (Language)
// Description: MovieRepository providing search and filtering methods for films.
// ============================================================================

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.moviebooking.model.Movie;

/**
 * MovieRepository
 * 
 * WHAT IT DOES:
 * Data access layer for Movie entities.
 * 
 * WHY IT IS NEEDED:
 * Supports title search (FR4), language filtering (FR11), and genre queries.
 */
@Repository
public interface MovieRepository extends JpaRepository<Movie, Long> {

    /**
     * findByMovieNameContainingIgnoreCaseOrGenreContainingIgnoreCase()
     * WHAT IT DOES: Searches for movies where either the title or genre contains the search string.
     * WHY IT IS NEEDED: Fulfills FR4 requirement: "match movie name or genre, case-insensitive".
     */
    List<Movie> findByMovieNameContainingIgnoreCaseOrGenreContainingIgnoreCase(String movieName, String genre);

    /**
     * findByMovieNameContainingIgnoreCase()
     * WHAT IT DOES: Case-insensitive search by movie title keyword.
     * WHY IT IS NEEDED: Powers the live search bar (FR4).
     */
    List<Movie> findByMovieNameContainingIgnoreCase(String movieName);

    /**
     * findByLanguageIgnoreCase()
     * WHAT IT DOES: Finds all movies in the given language.
     * WHY IT IS NEEDED: Powers the language dropdown selector (FR11).
     */
    List<Movie> findByLanguageIgnoreCase(String language);

    /**
     * findByGenreIgnoreCase()
     * WHAT IT DOES: Finds movies by genre category.
     * WHY IT IS NEEDED: Supports genre filtering.
     */
    List<Movie> findByGenreIgnoreCase(String genre);
}
