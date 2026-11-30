// ============================================================================
// FR number(s) implemented here: Main Application Orchestrator
// Description: Initializes all feature modules when the web page is loaded.
// ============================================================================

/**
 * App Initializer
 * 
 * WHAT IT DOES:
 * Listens for DOMContentLoaded and bootstraps LocationModule (FR3),
 * AuthModule (FR1 & FR2), and MoviesModule (FR4, FR8, FR11).
 * 
 * WHY IT IS NEEDED:
 * Clean, single point of entry for frontend execution without messy inline scripts.
 */
document.addEventListener('DOMContentLoaded', function() {
    console.log("===============================================================");
    console.log("🎬 Online Movie Ticket Booking System Frontend Loaded");
    console.log("===============================================================");

    // Initialize Location Module (FR3)
    if (window.LocationModule) {
        window.LocationModule.init();
    }

    // Initialize Authentication Module (FR1 & FR2)
    if (window.AuthModule) {
        window.AuthModule.init();
    }

    // Initialize Movies Catalog Module (FR4, FR8, FR11)
    if (window.MoviesModule) {
        window.MoviesModule.init();
    }

    // Listen for city changes to optionally refresh movie schedules
    window.addEventListener('cityChanged', function(e) {
        console.log(">>> City changed event received in app.js:", e.detail.city);
        if (window.MoviesModule) {
            window.MoviesModule.fetchMovies();
        }
    });
});
