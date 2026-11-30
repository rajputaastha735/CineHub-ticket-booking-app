package com.moviebooking.controller;

// ============================================================================
// FR number(s) implemented here: FR6 (Show Time Selection), FR8 (2D/3D Format), FR3 (Location)
// Description: ShowController REST API exposing endpoints to retrieve screening schedules
//              filtered by movie, theatre area, 2D/3D format, and date.
// ============================================================================

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.moviebooking.model.Show;
import com.moviebooking.service.ShowService;

/**
 * ShowController
 * 
 * WHAT IT DOES:
 * Exposes REST API endpoints for querying movie showtimes:
 *  - GET /api/shows?movieId=&area=&format=&date= : Returns shows matching filters.
 *  - GET /api/shows/movie/{movieId}              : Returns shows for a specific movie.
 *  - GET /api/shows/{id}                         : Returns single show details.
 * 
 * WHY IT IS NEEDED:
 * Fulfills Functional Requirements FR6 (Show Time) and FR8 (2D/3D Format Selection):
 * "Backend: ShowController GET /api/shows?movieId=&area=&format= returning shows
 * with theatre, time and format."
 */
@RestController
@RequestMapping("/api/shows")
@CrossOrigin(origins = "*")
public class ShowController {

    private final ShowService showService;

    public ShowController(ShowService showService) {
        this.showService = showService;
    }

    /**
     * getShows()
     * 
     * WHAT IT DOES:
     * Returns scheduled shows filtered by movieId, theatre area/city, 2D/3D format, and date.
     * 
     * WHY IT IS NEEDED:
     * Fulfills exact prompt requirement:
     * "ShowController GET /api/shows?movieId=&area=&format= returning shows with theatre, time and format."
     * HTTP: GET /api/shows?movieId=1&area=Koramangala&format=3D
     * 
     * @param movieId Optional movie ID
     * @param area Optional theatre area (e.g. Koramangala, Indiranagar, Whitefield, Jayanagar)
     * @param city Optional fallback alias for area
     * @param format Optional format ("2D" or "3D")
     * @param date Optional date string ("YYYY-MM-DD")
     * @return List of matching Show entities with theatre, time, format, price
     */
    @GetMapping
    public ResponseEntity<List<Show>> getShows(
            @RequestParam(required = false) Long movieId,
            @RequestParam(required = false) String area,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String format,
            @RequestParam(required = false) String date) {

        String location = (area != null && !area.trim().isEmpty()) ? area : city;
        List<Show> shows = showService.getShows(movieId, location, format, date);
        return ResponseEntity.ok(shows);
    }

    /**
     * getShowsByMovie()
     * HTTP: GET /api/shows/movie/{movieId}?city=Bangalore
     * Backward compatibility endpoint.
     */
    @GetMapping("/movie/{movieId}")
    public ResponseEntity<List<Show>> getShowsByMovie(
            @PathVariable Long movieId,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String area) {

        String location = (area != null && !area.trim().isEmpty()) ? area : city;
        List<Show> shows = showService.getShows(movieId, location, null, null);
        return ResponseEntity.ok(shows);
    }

    /**
     * getShowById()
     * HTTP: GET /api/shows/{id}
     * WHAT IT DOES: Returns single show details by ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<Show> getShowById(@PathVariable Long id) {
        Show show = showService.getShowById(id);
        if (show != null) {
            return ResponseEntity.ok(show);
        }
        return ResponseEntity.notFound().build();
    }
}
