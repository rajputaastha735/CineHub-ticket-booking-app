package com.moviebooking.controller;

// ============================================================================
// FR/NFR number(s) implemented here: Admin Actor & Management (UML Administrator), NFR5.2 (Maintenance Downtime Toggle)
// Description: AdminController REST API for administrator authentication, movie catalogue
//              management (add movie), theatre screening management (add show), and maintenance downtime control.
// ============================================================================

/*
 * ============================================================================
 * HOW THE ADMIN REST API WORKS (VIVA EXPLANATION):
 * ----------------------------------------------------------------------------
 * 1. UML ACTOR "ADMINISTRATOR":
 *    - In our SDLC diagrams, the Administrator maintains the cinema catalogue.
 *    - This controller exposes endpoints consumed by admin.html:
 *        POST /api/admin/login   : Verify administrator credentials
 *        POST /api/admin/movies  : Create a new movie entry
 *        POST /api/admin/shows   : Schedule a new movie show in a theatre
 *        GET  /api/admin/theatres: Retrieve list of theatres for dropdown selection
 *        GET  /api/admin/summary : Retrieve dashboard metrics (total movies, shows, etc.)
 * 
 * 2. AUTHENTICATION SCHEME:
 *    - Academic demonstration uses hard-coded credentials ("admin" / "admin123")
 *      defined in AdminService. Upon successful verification, an admin token is returned
 *      which admin.js stores in localStorage to maintain session state.
 * 
 * 3. ERROR HANDLING & HTTP STATUS CODES:
 *    - 200 OK: Successful login or data retrieval.
 *    - 201 Created: Movie or Show successfully created.
 *    - 400 Bad Request: Missing or invalid input payload.
 *    - 401 Unauthorized: Invalid admin credentials.
 * ============================================================================
 */

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.moviebooking.model.Movie;
import com.moviebooking.model.Show;
import com.moviebooking.model.Theatre;
import com.moviebooking.service.AdminService;

/**
 * AdminController
 * 
 * WHAT IT DOES:
 * Provides REST endpoints for cinema administrators to log in, add new movies,
 * add showtimes, and view operational summary metrics.
 * 
 * WHY IT IS NEEDED:
 * Satisfies the prompt requirement:
 * "Admin: a simple admin.html (hard-coded admin login) to add a movie and add a show.
 * Keep it very small and well commented."
 */
@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "*")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    /**
     * login()
     * HTTP: POST /api/admin/login
     * 
     * WHAT IT DOES:
     * Validates administrator login credentials ("admin" / "admin123").
     * 
     * @param loginRequest Map containing "username" and "password"
     * @return 200 OK with session token if valid, 401 Unauthorized if invalid
     */
    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, String> loginRequest) {
        String username = loginRequest.get("username");
        String password = loginRequest.get("password");

        Map<String, Object> response = new HashMap<>();

        if (adminService.verifyAdminLogin(username, password)) {
            response.put("success", true);
            response.put("token", "ADMIN_SESSION_TOKEN_" + System.currentTimeMillis());
            response.put("adminName", "System Administrator");
            response.put("message", "Administrator login successful.");
            return ResponseEntity.ok(response);
        } else {
            response.put("success", false);
            response.put("message", "Invalid admin username or password. Default is admin / admin123");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }
    }

    /**
     * addMovie()
     * HTTP: POST /api/admin/movies
     * 
     * WHAT IT DOES:
     * Saves a new Movie entity into the catalogue.
     * 
     * @param movie Movie entity details
     * @return 201 Created with saved Movie object
     */
    @PostMapping("/movies")
    public ResponseEntity<?> addMovie(@RequestBody Movie movie) {
        try {
            Movie savedMovie = adminService.addMovie(movie);
            return ResponseEntity.status(HttpStatus.CREATED).body(savedMovie);
        } catch (IllegalArgumentException e) {
            Map<String, String> err = new HashMap<>();
            err.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(err);
        } catch (Exception e) {
            Map<String, String> err = new HashMap<>();
            err.put("error", "Failed to add movie: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(err);
        }
    }

    /**
     * addShow()
     * HTTP: POST /api/admin/shows
     * 
     * WHAT IT DOES:
     * Schedules a screening of a Movie in a Theatre on a specified date and time.
     * 
     * @param request Map containing movieId, theatreId, showDate, showTime, format, pricePerSeat, screenName
     * @return 201 Created with saved Show object
     */
    @PostMapping("/shows")
    public ResponseEntity<?> addShow(@RequestBody Map<String, Object> request) {
        try {
            Long movieId = Long.valueOf(request.get("movieId").toString());
            Long theatreId = Long.valueOf(request.get("theatreId").toString());
            String showDate = (String) request.get("showDate");
            String showTime = (String) request.get("showTime");
            String format = (String) request.get("format");
            String screenName = (String) request.get("screenName");

            double pricePerSeat = 220.0;
            if (request.containsKey("pricePerSeat") && request.get("pricePerSeat") != null) {
                pricePerSeat = Double.parseDouble(request.get("pricePerSeat").toString());
            }

            Show savedShow = adminService.addShow(movieId, theatreId, showDate, showTime, format, pricePerSeat, screenName);
            return ResponseEntity.status(HttpStatus.CREATED).body(savedShow);
        } catch (IllegalArgumentException e) {
            Map<String, String> err = new HashMap<>();
            err.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(err);
        } catch (Exception e) {
            Map<String, String> err = new HashMap<>();
            err.put("error", "Failed to schedule show: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(err);
        }
    }

    /**
     * getAllTheatres()
     * HTTP: GET /api/admin/theatres
     * 
     * WHAT IT DOES:
     * Returns all registered theatres so admin can pick one when creating a show.
     */
    @GetMapping("/theatres")
    public ResponseEntity<List<Theatre>> getAllTheatres() {
        return ResponseEntity.ok(adminService.getAllTheatres());
    }

    /**
     * getSummaryStats()
     * HTTP: GET /api/admin/summary
     * 
     * WHAT IT DOES:
     * Returns total counts of movies, shows, theatres, bookings, and customers.
     */
    @GetMapping("/summary")
    public ResponseEntity<Map<String, Object>> getSummaryStats() {
        return ResponseEntity.ok(adminService.getSummaryStats());
    }

    /**
     * getMaintenanceStatus()
     * HTTP: GET /api/admin/maintenance
     * 
     * WHAT IT DOES:
     * Returns current maintenance downtime flag.
     */
    @GetMapping("/maintenance")
    public ResponseEntity<Map<String, Object>> getMaintenanceStatus() {
        Map<String, Object> resp = new HashMap<>();
        resp.put("downtime", adminService.isMaintenanceDowntime());
        resp.put("status", adminService.isMaintenanceDowntime() ? "MAINTENANCE_ACTIVE" : "OPERATIONAL");
        return ResponseEntity.ok(resp);
    }

    /**
     * toggleMaintenance()
     * HTTP: POST /api/admin/maintenance/toggle
     * 
     * WHAT IT DOES:
     * Toggles system downtime between true and false.
     * When downtime is true, payment endpoints reject requests and the Pay button is greyed out.
     */
    @PostMapping("/maintenance/toggle")
    public ResponseEntity<Map<String, Object>> toggleMaintenance() {
        boolean newDowntime = adminService.toggleMaintenance();
        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        resp.put("downtime", newDowntime);
        resp.put("message", "Maintenance downtime has been " + (newDowntime ? "ACTIVATED" : "DEACTIVATED") + ".");
        return ResponseEntity.ok(resp);
    }

    /**
     * setMaintenance()
     * HTTP: POST /api/admin/maintenance
     * 
     * WHAT IT DOES:
     * Explicitly sets maintenance downtime to requested boolean value.
     */
    @PostMapping("/maintenance")
    public ResponseEntity<Map<String, Object>> setMaintenance(@RequestBody(required = false) Map<String, Object> payload) {
        boolean downtime = false;
        if (payload != null && payload.containsKey("downtime")) {
            downtime = Boolean.parseBoolean(payload.get("downtime").toString());
        }
        adminService.setMaintenance(downtime);

        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        resp.put("downtime", downtime);
        resp.put("message", "Maintenance downtime set to: " + downtime);
        return ResponseEntity.ok(resp);
    }
}
