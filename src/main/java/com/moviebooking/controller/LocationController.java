package com.moviebooking.controller;

// ============================================================================
// FR number(s) implemented here: FR3 (Location/Address Selection - Manual or Live Geolocation)
// Description: LocationController REST API for areas, theatre queries by area, and GPS mapping.
// ============================================================================

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.moviebooking.model.Theatre;
import com.moviebooking.service.LocationService;

/**
 * LocationController
 * 
 * WHAT IT DOES:
 * Exposes REST API endpoints for:
 *  - GET /api/locations         : Returns list of supported cinema areas and cities.
 *  - GET /api/theatres?area=... : Returns theatres located in the specified area.
 *  - GET /api/locations/detect  : Resolves GPS coordinates to the nearest theatre area.
 * 
 * WHY IT IS NEEDED:
 * Fulfills Functional Requirement FR3:
 * "Backend: LocationController GET /api/locations returns the list of areas;
 * GET /api/theatres?area=... returns theatres in that area."
 */
@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class LocationController {

    private final LocationService locationService;

    /**
     * Constructor injection for LocationService.
     */
    public LocationController(LocationService locationService) {
        this.locationService = locationService;
    }

    /**
     * getLocations()
     * 
     * WHAT IT DOES: Returns all supported theatre areas (Koramangala, Indiranagar, etc.) and cities.
     * WHY IT IS NEEDED: Fulfills FR3 requirement for "GET /api/locations returns the list of areas".
     * HTTP: GET /api/locations
     */
    @GetMapping("/locations")
    public ResponseEntity<List<String>> getLocations() {
        return ResponseEntity.ok(locationService.getAllAreas());
    }

    /**
     * getCities()
     * Backward compatibility endpoint for /api/locations/cities.
     */
    @GetMapping("/locations/cities")
    public ResponseEntity<List<String>> getCities() {
        return ResponseEntity.ok(locationService.getAllAreas());
    }

    /**
     * getTheatres()
     * 
     * WHAT IT DOES:
     * Returns a list of cinema theatres filtered by the requested area or city.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR3 requirement: "GET /api/theatres?area=... returns theatres in that area".
     * HTTP: GET /api/theatres?area=Koramangala
     * 
     * @param area Optional area filter parameter
     * @param city Optional fallback city parameter
     * @return List of matching Theatre entities
     */
    @GetMapping("/theatres")
    public ResponseEntity<List<Theatre>> getTheatres(
            @RequestParam(required = false) String area,
            @RequestParam(required = false) String city) {

        String target = (area != null && !area.trim().isEmpty()) ? area : city;
        return ResponseEntity.ok(locationService.getTheatresByArea(target));
    }

    /**
     * getTheatresNested()
     * Backward compatibility endpoint for /api/locations/theatres.
     */
    @GetMapping("/locations/theatres")
    public ResponseEntity<List<Theatre>> getTheatresNested(
            @RequestParam(required = false) String area,
            @RequestParam(required = false) String city) {

        String target = (area != null && !area.trim().isEmpty()) ? area : city;
        return ResponseEntity.ok(locationService.getTheatresByArea(target));
    }

    /**
     * detectCity()
     * 
     * WHAT IT DOES:
     * Resolves incoming latitude and longitude to the nearest theatre area using
     * Euclidean distance comparison.
     * 
     * WHY IT IS NEEDED:
     * Supports live GPS location resolution for FR3.
     * HTTP: GET /api/locations/detect?lat=12.93&lng=77.62
     */
    @GetMapping("/locations/detect")
    public ResponseEntity<Map<String, String>> detectCity(
            @RequestParam double lat,
            @RequestParam double lng) {

        String nearestArea = locationService.resolveCoordinatesToNearestArea(lat, lng);

        Map<String, String> response = new HashMap<>();
        response.put("area", nearestArea);
        response.put("city", nearestArea); // backward compatibility
        response.put("message", "Nearest cinema area detected: " + nearestArea);
        return ResponseEntity.ok(response);
    }
}
