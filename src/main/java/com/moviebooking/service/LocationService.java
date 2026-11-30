package com.moviebooking.service;

// ============================================================================
// FR number(s) implemented here: FR3 (Manual and Live Location Selection)
// Description: LocationService managing supported theatre areas, city listings,
//              theatre venue lookups, and Euclidean GPS coordinate distance mapping.
// ============================================================================

/*
 * ============================================================================
 * HOW FR3 WORKS (VIVA EXPLANATION):
 * ----------------------------------------------------------------------------
 * 1. The user can choose their location in two ways:
 *    a) MANUALLY: By searching or picking from a dropdown of supported theatre areas
 *       (Koramangala, Indiranagar, Whitefield, Jayanagar) or major Indian cities.
 *    b) LIVE LOCATION: By clicking "Use my live location", which requests the device's
 *       GPS coordinates via the browser's navigator.geolocation API.
 * 
 * 2. GEOLOCATION DISTANCE FORMULA (Euclidean 2D Approximation):
 *    Distance d = Math.sqrt(Math.pow(userLat - targetLat, 2) + Math.pow(userLng - targetLng, 2))
 *    - WHY THIS FORMULA:
 *      Within an urban metropolitan area like Bengaluru (~30 km radius), the curvature
 *      of the Earth has negligible effect on relative distances.
 *      The Pythagorean Euclidean distance formula calculates straight-line coordinate
 *      distance instantly and reliably identifies the closest cinema theatre without
 *      the computational overhead of spherical Haversine trigonometry.
 * 
 * 3. GRACEFUL PERMISSION HANDLING:
 *    If the user denies GPS permissions or the device lacks GPS, the frontend catches
 *    the error and displays a friendly notice ("Location access denied. Please select
 *    manually"), falling back cleanly without crashing.
 * 
 * 4. PERSISTENCE & HEADER DISPLAY:
 *    The chosen location is saved to browser localStorage ('selectedLocation') and
 *    displayed in the main navigation header (e.g. "📍 Koramangala").
 * ============================================================================
 */

import java.util.Arrays;
import java.util.List;
import org.springframework.stereotype.Service;

import com.moviebooking.model.Theatre;
import com.moviebooking.repository.TheatreRepository;

/**
 * LocationService
 * 
 * WHAT IT DOES:
 * Provides business logic for querying cinema areas and resolving GPS coordinates
 * to the closest theatre location using Euclidean distance.
 * 
 * WHY IT IS NEEDED:
 * Fulfills Functional Requirement FR3:
 * "user can select the address manually OR by enabling live location."
 */
@Service
public class LocationService {

    private final TheatreRepository theatreRepository;

    // Supported theatre areas and metropolitan cities
    private final List<String> supportedAreas = Arrays.asList(
        "Koramangala",
        "Indiranagar",
        "Whitefield",
        "Jayanagar",
        "Bengaluru",
        "Mumbai",
        "Delhi",
        "Hyderabad"
    );

    // Theatre coordinates for GPS nearest-theatre calculation (FR3)
    // 1. Koramangala (PVR Forum Mall)
    private static final double LAT_KORAMANGALA = 12.9352;
    private static final double LNG_KORAMANGALA = 77.6245;

    // 2. Indiranagar (INOX Lido)
    private static final double LAT_INDIRANAGAR = 12.9784;
    private static final double LNG_INDIRANAGAR = 77.6408;

    // 3. Whitefield (Cinepolis Forum Shantiniketan)
    private static final double LAT_WHITEFIELD = 12.9698;
    private static final double LNG_WHITEFIELD = 77.7499;

    // 4. Jayanagar (PVR Vega City)
    private static final double LAT_JAYANAGAR = 12.9308;
    private static final double LNG_JAYANAGAR = 77.5838;

    /**
     * Constructor injection for TheatreRepository.
     */
    public LocationService(TheatreRepository theatreRepository) {
        this.theatreRepository = theatreRepository;
    }

    /**
     * getAllAreas()
     * WHAT IT DOES: Returns all supported cinema areas and cities.
     * WHY IT IS NEEDED: Fulfills FR3 requirement for LocationController GET /api/locations.
     */
    public List<String> getAllAreas() {
        return supportedAreas;
    }

    /**
     * getSupportedCities()
     * WHAT IT DOES: Backward compatibility alias for getAllAreas.
     */
    public List<String> getSupportedCities() {
        return supportedAreas;
    }

    /**
     * getTheatresByArea()
     * 
     * WHAT IT DOES:
     * Searches the H2 database for theatres located in a specific area.
     * If no area is given or area is "ALL" or "Bengaluru", returns all theatres.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR3 requirement: "GET /api/theatres?area=... returns theatres in that area".
     * 
     * @param area Area name (e.g., Koramangala, Indiranagar, Whitefield, Jayanagar)
     * @return List of matching Theatre entities
     */
    public List<Theatre> getTheatresByArea(String area) {
        if (area == null || area.trim().isEmpty() || area.equalsIgnoreCase("ALL") || area.equalsIgnoreCase("Bengaluru")) {
            return theatreRepository.findAll();
        }
        return theatreRepository.findByLocationContainingIgnoreCase(area.trim());
    }

    /**
     * getTheatresByCity()
     * Alias for getTheatresByArea to support existing callers.
     */
    public List<Theatre> getTheatresByCity(String location) {
        return getTheatresByArea(location);
    }

    /**
     * resolveCoordinatesToNearestArea()
     * 
     * WHAT IT DOES:
     * Takes GPS latitude and longitude, compares distance to each of our 4 Bengaluru
     * theatre areas using the Euclidean distance formula, and returns the closest area.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR3 live location matching requirement:
     * "find the nearest of our theatre areas by comparing latitude/longitude with
     * a simple distance formula, and explain the formula in a comment."
     * 
     * @param latitude User's GPS latitude
     * @param longitude User's GPS longitude
     * @return Name of closest theatre area (e.g. "Koramangala", "Indiranagar", etc.)
     */
    public String resolveCoordinatesToNearestArea(double latitude, double longitude) {
        // Step 1: Compute Euclidean distance d = sqrt((lat1 - lat2)^2 + (lng1 - lng2)^2)
        // to each of the 4 Bengaluru cinema locations:
        double dKoramangala = Math.sqrt(Math.pow(latitude - LAT_KORAMANGALA, 2) + Math.pow(longitude - LNG_KORAMANGALA, 2));
        double dIndiranagar  = Math.sqrt(Math.pow(latitude - LAT_INDIRANAGAR,  2) + Math.pow(longitude - LNG_INDIRANAGAR,  2));
        double dWhitefield   = Math.sqrt(Math.pow(latitude - LAT_WHITEFIELD,   2) + Math.pow(longitude - LNG_WHITEFIELD,   2));
        double dJayanagar    = Math.sqrt(Math.pow(latitude - LAT_JAYANAGAR,    2) + Math.pow(longitude - LNG_JAYANAGAR,    2));

        // Step 2: Determine which Bengaluru area has the smallest distance
        double minDistance = dKoramangala;
        String nearestArea = "Koramangala";

        if (dIndiranagar < minDistance) {
            minDistance = dIndiranagar;
            nearestArea = "Indiranagar";
        }
        if (dWhitefield < minDistance) {
            minDistance = dWhitefield;
            nearestArea = "Whitefield";
        }
        if (dJayanagar < minDistance) {
            minDistance = dJayanagar;
            nearestArea = "Jayanagar";
        }

        // Step 3: Check if the user is outside Karnataka / in another major metropolitan city
        double dMumbai = Math.sqrt(Math.pow(latitude - 19.0760, 2) + Math.pow(longitude - 72.8777, 2));
        double dDelhi = Math.sqrt(Math.pow(latitude - 28.6139, 2) + Math.pow(longitude - 77.2090, 2));
        double dHyderabad = Math.sqrt(Math.pow(latitude - 17.3850, 2) + Math.pow(longitude - 78.4867, 2));

        if (dMumbai < minDistance) {
            minDistance = dMumbai;
            nearestArea = "Mumbai";
        }
        if (dDelhi < minDistance) {
            minDistance = dDelhi;
            nearestArea = "Delhi";
        }
        if (dHyderabad < minDistance) {
            minDistance = dHyderabad;
            nearestArea = "Hyderabad";
        }

        return nearestArea;
    }

    /**
     * resolveCoordinatesToCity()
     * Alias for resolveCoordinatesToNearestArea.
     */
    public String resolveCoordinatesToCity(double latitude, double longitude) {
        return resolveCoordinatesToNearestArea(latitude, longitude);
    }
}
