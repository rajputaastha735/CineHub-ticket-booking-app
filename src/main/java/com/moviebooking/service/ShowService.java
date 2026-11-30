package com.moviebooking.service;

// ============================================================================
// FR number(s) implemented here: FR6 (Show Time Selection), FR8 (2D/3D Format), FR3 (Location)
// Description: ShowService managing screening schedules, show times, 2D/3D formats,
//              and theatre associations.
// ============================================================================

/*
 * ============================================================================
 * HOW FR6 & FR8 WORK (VIVA EXPLANATION):
 * ----------------------------------------------------------------------------
 * 1. FR6: SHOW TIME SELECTION
 *    - The system allows the user to choose their preferred screening date (next 3 days:
 *      Today, Tomorrow, Day After Tomorrow) and time slot (e.g., 10:00 AM, 01:30 PM,
 *      06:30 PM, 09:45 PM).
 *    - When viewing shows scheduled for TODAY, the frontend checks current device time.
 *      Any showtime that has already elapsed is dynamically marked DISABLED with a
 *      tooltip ("Show time has passed"), preventing bookings for past shows.
 * 
 * 2. FR8: 2D & 3D FORMAT SELECTION
 *    - Each show entity explicitly records its screening format: "2D" or "3D".
 *    - The frontend provides a format toggle ("All", "2D", "3D").
 *    - The backend filters shows based on format, allowing users to choose between
 *      standard 2D screening or immersive 3D RealD cinema.
 * 
 * 3. THEATRE GROUPING & SEAT PAGE TRANSITION:
 *    - Shows are retrieved via GET /api/shows?movieId=&area=&format=&date= and
 *      grouped by multiplex theatre in the UI.
 *    - Clicking a time button saves the chosen showId in browser sessionStorage and
 *      navigates to booking.html to render the visual seat matrix for that exact hall.
 * ============================================================================
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

import com.moviebooking.model.Show;
import com.moviebooking.repository.ShowRepository;

/**
 * ShowService
 * 
 * WHAT IT DOES:
 * Encapsulates queries for scheduled movie screenings, filtering by movie,
 * theatre area, 2D/3D format, and date.
 * 
 * WHY IT IS NEEDED:
 * Fulfills FR6 (Show Time Selection) and FR8 (2D/3D Format Selection).
 */
@Service
public class ShowService {

    // ============================================================================
    // NFR2 PERFORMANCE OPTIMIZATION: IN-MEMORY CACHE FOR SHOWS (60-SECOND TTL)
    // ============================================================================
    /*
     * WHY THIS TECHNIQUE IS USED (VIVA EXPLANATION):
     * When blockbuster movies release, users rapidly query showtimes across multiple
     * areas and 2D/3D formats. Caching filtered show combinations in an in-memory
     * ConcurrentHashMap for 60 seconds (SHOW_CACHE_TTL_MS) drastically reduces database
     * read contention, serving flash spikes with sub-millisecond in-memory speed.
     */
    public static final long SHOW_CACHE_TTL_MS = 60_000L; // 60 seconds

    private static class ShowCacheEntry {
        final List<Show> data;
        final long timestamp;

        ShowCacheEntry(List<Show> data) {
            this.data = data;
            this.timestamp = System.currentTimeMillis();
        }

        boolean isExpired() {
            return (System.currentTimeMillis() - this.timestamp) > SHOW_CACHE_TTL_MS;
        }
    }

    private final Map<String, ShowCacheEntry> showCache = new ConcurrentHashMap<>();

    private final ShowRepository showRepository;

    public ShowService(ShowRepository showRepository) {
        this.showRepository = showRepository;
    }

    /**
     * getAllShows()
     * WHAT IT DOES: Returns all shows in the database.
     */
    public List<Show> getAllShows() {
        return showRepository.findAll();
    }

    /**
     * getShowById()
     * WHAT IT DOES: Returns show by primary key ID.
     */
    public Show getShowById(Long id) {
        return showRepository.findById(id).orElse(null);
    }

    /**
     * getShows()
     * 
     * WHAT IT DOES:
     * Filters all scheduled shows by movieId, theatre area/city, format ("2D"/"3D"),
     * and screening date using plain beginner-friendly for-loops.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR6 and FR8 backend requirement:
     * "ShowController GET /api/shows?movieId=&area=&format= returning shows with theatre, time and format."
     * 
     * @param movieId Optional movie ID filter
     * @param area Optional theatre area / city filter (e.g. Koramangala, Indiranagar, Whitefield, Jayanagar)
     * @param format Optional screening format ("2D" or "3D")
     * @param date Optional date string ("YYYY-MM-DD")
     * @return List of matching Show entities
     */
    public List<Show> getShows(Long movieId, String area, String format, String date) {
        String cacheKey = "SHOWS_" + (movieId != null ? movieId : "ALL") + "_" +
                          (area != null ? area.trim().toLowerCase() : "ALL") + "_" +
                          (format != null ? format.trim().toUpperCase() : "ALL") + "_" +
                          (date != null ? date.trim() : "ALL");

        ShowCacheEntry cached = showCache.get(cacheKey);
        if (cached != null && !cached.isExpired()) {
            System.out.println(">>> [NFR2 Cache HIT] Returning cached shows for key: " + cacheKey + " (valid for 60s TTL)");
            return cached.data;
        }

        System.out.println(">>> [NFR2 Cache MISS] Querying database for shows (key: " + cacheKey + ")");
        List<Show> all = showRepository.findAll();
        List<Show> filtered = new ArrayList<>();

        for (Show s : all) {
            // 1. Filter by Movie ID
            if (movieId != null && s.getMovie() != null) {
                if (!s.getMovie().getId().equals(movieId)) {
                    continue;
                }
            }

            // 2. Filter by Theatre Area or City
            if (area != null && !area.trim().isEmpty() && !area.equalsIgnoreCase("ALL") && !area.equalsIgnoreCase("Bengaluru")) {
                if (s.getTheatre() == null || s.getTheatre().getLocation() == null) {
                    continue;
                }
                String loc = s.getTheatre().getLocation().toLowerCase();
                String targetArea = area.trim().toLowerCase();
                if (!loc.contains(targetArea)) {
                    continue;
                }
            }

            // 3. Filter by Format (FR8: "2D" or "3D")
            if (format != null && !format.trim().isEmpty() && !format.equalsIgnoreCase("ALL")) {
                if (s.getFormat() == null || !s.getFormat().equalsIgnoreCase(format.trim())) {
                    continue;
                }
            }

            // 4. Filter by Date (YYYY-MM-DD)
            if (date != null && !date.trim().isEmpty()) {
                if (s.getShowDate() == null || !s.getShowDate().equals(date.trim())) {
                    continue;
                }
            }

            filtered.add(s);
        }

        // Cache filtered result
        showCache.put(cacheKey, new ShowCacheEntry(filtered));

        return filtered;
    }

    /**
     * evictCache()
     * WHAT IT DOES: Clears in-memory shows cache.
     * WHY IT IS NEEDED: Ensures newly scheduled shows are immediately visible.
     */
    public void evictCache() {
        showCache.clear();
        System.out.println(">>> [NFR2 Cache EVICT] Show screening cache evicted.");
    }

    /**
     * getShowsForMovie()
     * Backward compatibility method for existing controllers/callers.
     */
    public List<Show> getShowsForMovie(Long movieId, String location) {
        return getShows(movieId, location, null, null);
    }
}
