package com.moviebooking.service;

// ============================================================================
// FR/NFR number(s) implemented here: Admin Actor & Management, NFR5.2 (Maintenance Downtime Toggle)
// Description: AdminService managing administrative actions: hard-coded authentication,
//              adding new cinema movies, scheduling new theatre shows, and toggling maintenance downtime.
// ============================================================================

/*
 * ============================================================================
 * HOW THE ADMIN ACTOR WORKS (VIVA EXPLANATION):
 * ----------------------------------------------------------------------------
 * 1. UML ACTOR "ADMINISTRATOR":
 *    - In our SDLC Use Case & Class diagrams, the Administrator is a secondary actor
 *      responsible for catalogue maintenance: adding new movie releases and scheduling
 *      theatre showtimes with ticket pricing.
 * 
 * 2. HARD-CODED ADMIN CREDENTIALS:
 *    - For academic demonstration and ease of grading, admin access uses a simple
 *      hard-coded credential check: username "admin", password "admin123".
 * 
 * 3. ADD MOVIE:
 *    - Saves a new Movie entity with title, genre, language, rating, trailer URL,
 *      poster URL, and synopsis.
 * 
 * 4. ADD SHOW:
 *    - Associates a Movie and Theatre with a screening date, showtime (e.g. "10:00 AM"),
 *      format ("2D" or "3D"), and base seat ticket price (e.g. Rs. 220.0).
 * ============================================================================
 */

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

import com.moviebooking.model.Movie;
import com.moviebooking.model.Show;
import com.moviebooking.model.Theatre;
import com.moviebooking.repository.BookingRepository;
import com.moviebooking.repository.CustomerRepository;
import com.moviebooking.repository.MovieRepository;
import com.moviebooking.repository.ShowRepository;
import com.moviebooking.repository.TheatreRepository;

/**
 * AdminService
 * 
 * WHAT IT DOES:
 * Encapsulates administrative operations: admin authentication, movie creation,
 * show scheduling, and system summary statistics.
 * 
 * WHY IT IS NEEDED:
 * Fulfills prompt requirement:
 * "Admin: a simple admin.html (hard-coded admin login) to add a movie and add a show.
 * Keep it very small and well commented."
 */
@Service
public class AdminService {

    private final MovieRepository movieRepository;
    private final ShowRepository showRepository;
    private final TheatreRepository theatreRepository;
    private final BookingRepository bookingRepository;
    private final CustomerRepository customerRepository;
    private final MovieService movieService;
    private final ShowService showService;
    private final MaintenanceService maintenanceService;

    public AdminService(MovieRepository movieRepository,
                        ShowRepository showRepository,
                        TheatreRepository theatreRepository,
                        BookingRepository bookingRepository,
                        CustomerRepository customerRepository,
                        MovieService movieService,
                        ShowService showService,
                        MaintenanceService maintenanceService) {
        this.movieRepository = movieRepository;
        this.showRepository = showRepository;
        this.theatreRepository = theatreRepository;
        this.bookingRepository = bookingRepository;
        this.customerRepository = customerRepository;
        this.movieService = movieService;
        this.showService = showService;
        this.maintenanceService = maintenanceService;
    }

    /**
     * verifyAdminLogin()
     * WHAT IT DOES: Validates hard-coded administrator credentials.
     * 
     * @param username Admin username
     * @param password Admin password
     * @return true if credentials match "admin" / "admin123", false otherwise
     */
    public boolean verifyAdminLogin(String username, String password) {
        return "admin".equalsIgnoreCase(username) && "admin123".equals(password);
    }

    /**
     * addMovie()
     * WHAT IT DOES: Saves a new Movie entity into the database.
     * 
     * @param movie Movie object with details
     * @return Saved Movie entity with generated ID
     */
    public Movie addMovie(Movie movie) {
        if (movie.getMovieName() == null || movie.getMovieName().trim().isEmpty()) {
            throw new IllegalArgumentException("Movie title cannot be empty.");
        }
        if (movie.getRating() <= 0) {
            movie.setRating(4.5);
        }
        if (movie.getPosterUrl() == null || movie.getPosterUrl().trim().isEmpty()) {
            movie.setPosterUrl("https://images.unsplash.com/photo-1489599849927-2ee91cede3ba?w=600");
        }
        Movie saved = movieRepository.save(movie);
        // NFR2 Cache Invalidation: Evict in-memory movie cache so new release shows immediately
        movieService.evictCache();
        return saved;
    }

    /**
     * addShow()
     * WHAT IT DOES: Creates and schedules a new Show for a movie in a specific theatre.
     * 
     * @param movieId Primary key of Movie
     * @param theatreId Primary key of Theatre
     * @param showDate Screening date (YYYY-MM-DD)
     * @param showTime Screening time (e.g. "10:00 AM")
     * @param format "2D" or "3D"
     * @param pricePerSeat Price in INR
     * @param screenName Screen / Auditorium name
     * @return Saved Show entity
     */
    public Show addShow(Long movieId, Long theatreId, String showDate, String showTime, String format, double pricePerSeat, String screenName) {
        Movie movie = movieRepository.findById(movieId).orElse(null);
        if (movie == null) {
            throw new IllegalArgumentException("Movie not found with ID: " + movieId);
        }

        Theatre theatre = theatreRepository.findById(theatreId).orElse(null);
        if (theatre == null) {
            throw new IllegalArgumentException("Theatre not found with ID: " + theatreId);
        }

        if (showDate == null || showDate.trim().isEmpty()) {
            throw new IllegalArgumentException("Show date is required.");
        }
        if (showTime == null || showTime.trim().isEmpty()) {
            throw new IllegalArgumentException("Show time is required.");
        }

        String fmt = (format != null && format.equalsIgnoreCase("3D")) ? "3D" : "2D";
        double price = pricePerSeat > 0 ? pricePerSeat : 220.0;

        Show show = new Show(movie, theatre, showDate.trim(), showTime.trim(), fmt, price);
        Show saved = showRepository.save(show);
        // NFR2 Cache Invalidation: Evict in-memory shows cache so newly scheduled screening appears
        showService.evictCache();
        return saved;
    }

    /**
     * getSummaryStats()
     * WHAT IT DOES: Returns quick statistics counts for the admin dashboard.
     */
    public Map<String, Object> getSummaryStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalMovies", movieRepository.count());
        stats.put("totalShows", showRepository.count());
        stats.put("totalTheatres", theatreRepository.count());
        stats.put("totalBookings", bookingRepository.count());
        stats.put("totalCustomers", customerRepository.count());
        return stats;
    }

    public List<Theatre> getAllTheatres() {
        return theatreRepository.findAll();
    }

    /**
     * isMaintenanceDowntime()
     * Queries whether scheduled maintenance downtime is active.
     */
    public boolean isMaintenanceDowntime() {
        return maintenanceService.isDowntime();
    }

    /**
     * toggleMaintenance()
     * Inverts the maintenance downtime state (true <-> false).
     */
    public boolean toggleMaintenance() {
        return maintenanceService.toggleDowntime();
    }

    /**
     * setMaintenance()
     * Explicitly sets maintenance downtime status.
     */
    public void setMaintenance(boolean downtime) {
        maintenanceService.setDowntime(downtime);
    }
}
