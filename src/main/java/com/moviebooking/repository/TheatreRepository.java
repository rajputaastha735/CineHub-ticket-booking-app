package com.moviebooking.repository;

// ============================================================================
// FR number(s) implemented here: FR3 (Location/City Selection)
// Description: TheatreRepository interface providing queries to fetch theatres by location/area.
// ============================================================================

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.moviebooking.model.Theatre;

/**
 * TheatreRepository
 * 
 * WHAT IT DOES:
 * Data access layer for Theatre entities in H2 database.
 * 
 * WHY IT IS NEEDED:
 * Query theatres by location (e.g. Koramangala, Indiranagar, Whitefield, Jayanagar, Bengaluru).
 */
@Repository
public interface TheatreRepository extends JpaRepository<Theatre, Long> {

    /**
     * findByLocationContainingIgnoreCase()
     * WHAT IT DOES: Searches for theatres located in a specific locality, area or city.
     * WHY IT IS NEEDED: Supports filtering multiplexes by Bengaluru areas (FR3).
     */
    List<Theatre> findByLocationContainingIgnoreCase(String location);
}
