package com.moviebooking.controller;

// ============================================================================
// FR number(s) implemented here: FR11 (Preferred Language Selection)
// Description: LanguageController exposing REST endpoints for supported languages
//              and language-filtered movie discovery.
// ============================================================================

/*
 * ============================================================================
 * HOW THE REST API APPROACH WORKS (BEGINNER'S GUIDE / VIVA):
 * ----------------------------------------------------------------------------
 * 1. REST ENDPOINT (GET /api/languages):
 *    - In RESTful architecture, resources are requested via standard HTTP verbs.
 *    - GET /api/languages returns HTTP 200 OK with a lightweight JSON array
 *      listing each supported language (code, English name, and native script).
 *    - This allows the frontend dropdown to remain loosely coupled to the backend.
 * 
 * 2. PERFORMANCE & ZERO REDUNDANCY:
 *    - Instead of translating text on the server and re-sending entire HTML pages,
 *      the frontend holds the translation dictionary in JavaScript memory.
 *    - The backend only serves this tiny JSON configuration once, making page
 *      interactions instant, offline-capable, and bandwidth-efficient.
 * ============================================================================
 */

import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.moviebooking.model.Movie;
import com.moviebooking.service.LanguageService;

/**
 * LanguageController
 * 
 * WHAT IT DOES:
 * Exposes REST endpoints for the language selection feature (FR11):
 * - GET /api/languages : returns supported languages (English, Hindi, Kannada)
 * - GET /api/languages/{lang}/movies : returns movies in the selected language
 * 
 * WHY IT IS NEEDED:
 * Fulfills FR11: "Backend: a tiny endpoint GET /api/languages listing supported languages.
 * Comment the approach so a beginner understands it."
 */
@RestController
@RequestMapping("/api/languages")
@CrossOrigin(origins = "*")
public class LanguageController {

    private final LanguageService languageService;

    public LanguageController(LanguageService languageService) {
        this.languageService = languageService;
    }

    /**
     * getSupportedLanguages()
     * 
     * WHAT IT DOES:
     * Handles HTTP GET /api/languages.
     * Returns the list of officially supported languages with ISO codes and native scripts.
     * 
     * @return 200 OK with list of language metadata maps
     */
    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getSupportedLanguages() {
        return ResponseEntity.ok(languageService.getSupportedLanguages());
    }

    /**
     * getMoviesByLanguage()
     * 
     * WHAT IT DOES:
     * Handles HTTP GET /api/languages/{lang}/movies.
     * Returns movies available in the specified language (e.g. "Kannada" or "kn").
     * 
     * @param lang Language code or name
     * @return 200 OK with list of matching Movie entities
     */
    @GetMapping("/{lang}/movies")
    public ResponseEntity<List<Movie>> getMoviesByLanguage(@PathVariable String lang) {
        return ResponseEntity.ok(languageService.getMoviesByLanguage(lang));
    }
}
