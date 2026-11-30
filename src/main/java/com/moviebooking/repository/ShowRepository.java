package com.moviebooking.repository;

// ============================================================================
// FR number(s) implemented here: FR3 (Location), FR5 (Seats), FR6 (Show Time), FR8 (2D/3D)
// Description: ShowRepository providing queries to find movie screenings by theatre or movie.
// ============================================================================

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.moviebooking.model.Show;

/**
 * ShowRepository
 * 
 * WHAT IT DOES:
 * Data access layer for scheduled movie shows.
 * 
 * WHY IT IS NEEDED:
 * Query shows for a movie by ID, screening date, or theatre location.
 */
@Repository
public interface ShowRepository extends JpaRepository<Show, Long> {

    /**
     * findByMovieId()
     * WHAT IT DOES: Finds all shows for a given movie.
     * WHY IT IS NEEDED: Used when user clicks on a movie to see showtimes.
     */
    List<Show> findByMovieId(Long movieId);

    /**
     * findByMovieIdAndTheatre_LocationContainingIgnoreCase()
     * WHAT IT DOES: Finds shows for a movie in a specific area/city.
     * WHY IT IS NEEDED: Filters showtimes by user's chosen location (FR3).
     */
    List<Show> findByMovieIdAndTheatre_LocationContainingIgnoreCase(Long movieId, String location);

    /**
     * findByTheatreId()
     * WHAT IT DOES: Finds all shows playing in a specific theatre.
     */
    List<Show> findByTheatreId(Long theatreId);
}
