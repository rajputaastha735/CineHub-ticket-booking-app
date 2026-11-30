package com.moviebooking.service;

// ============================================================================
// FR number(s) implemented here: FR11 (Preferred Language Selection / i18n)
// Description: LanguageService managing supported language catalogue (English,
//              Hindi, Kannada) and language-filtered movie catalogue queries.
// ============================================================================

/*
 * ============================================================================
 * HOW FR11 (LANGUAGE SELECTION & i18n) WORKS (BEGINNER'S GUIDE / VIVA):
 * ----------------------------------------------------------------------------
 * 1. WHAT IS INTERNATIONALIZATION (i18n)?
 *    - "i18n" stands for Internationalization (the letter 'i' followed by 18
 *      characters, ending in 'n'). It is the process of designing software so that
 *      it can adapt to various languages and regional preferences without code changes.
 * 
 * 2. CLIENT-SERVER SEPARATION OF LOCALIZATION:
 *    - Backend (Spring Boot): Exposes GET /api/languages returning the canonical
 *      catalogue of supported languages (English, Hindi, and Kannada) with their
 *      standard ISO-639 language codes ("en", "hi", "kn") and native scripts.
 *    - Frontend (language.js): Maintains an in-memory dictionary of translations for
 *      key UI elements (navigation, buttons, headings, seat legends, payment labels).
 *      It uses HTML5 data-i18n="key" attributes so `applyLanguage()` can swap text
 *      instantaneously in the DOM without requiring a full page refresh.
 * 
 * 3. PERSISTENCE VIA BROWSER LOCALSTORAGE:
 *    - When the user chooses a language from the header dropdown, the selected code
 *      ("en", "hi", or "kn") is saved to browser localStorage under 'preferred_language'.
 *    - When the user navigates across different pages (index.html -> booking.html ->
 *      payment.html -> tickets.html), each page reads localStorage on DOMContentLoaded
 *      and immediately renders in the user's chosen language.
 * ============================================================================
 */

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

import com.moviebooking.model.Movie;
import com.moviebooking.repository.MovieRepository;

/**
 * LanguageService
 * 
 * WHAT IT DOES:
 * 1. Provides the official list of supported languages (English, Hindi, Kannada).
 * 2. Filters movies by audio language.
 * 
 * WHY IT IS NEEDED:
 * Fulfills Functional Requirement FR11:
 * "the user can select the preferred language. Backend: a tiny endpoint GET /api/languages
 * listing supported languages. Comment the approach so a beginner understands it."
 */
@Service
public class LanguageService {

    private final MovieRepository movieRepository;

    public LanguageService(MovieRepository movieRepository) {
        this.movieRepository = movieRepository;
    }

    /**
     * getSupportedLanguages()
     * 
     * WHAT IT DOES:
     * Returns a list of language objects containing language code, English display name,
     * native script display name, and country/region locale.
     * 
     * WHY IT IS NEEDED:
     * Provides the backend registry of supported languages for the frontend language selector.
     * 
     * @return List of maps representing supported languages
     */
    public List<Map<String, Object>> getSupportedLanguages() {
        List<Map<String, Object>> list = new ArrayList<>();

        Map<String, Object> english = new HashMap<>();
        english.put("code", "en");
        english.put("name", "English");
        english.put("nativeName", "English");
        english.put("direction", "ltr");
        list.add(english);

        Map<String, Object> hindi = new HashMap<>();
        hindi.put("code", "hi");
        hindi.put("name", "Hindi");
        hindi.put("nativeName", "हिंदी");
        hindi.put("direction", "ltr");
        list.add(hindi);

        Map<String, Object> kannada = new HashMap<>();
        kannada.put("code", "kn");
        kannada.put("name", "Kannada");
        kannada.put("nativeName", "ಕನ್ನಡ");
        kannada.put("direction", "ltr");
        list.add(kannada);

        return list;
    }

    /**
     * getMoviesByLanguage()
     * 
     * WHAT IT DOES:
     * Filters movie catalogue by audio language (supports both ISO code e.g. "kn"
     * and full name e.g. "Kannada").
     * 
     * @param language Language code or name
     * @return List of matching movies
     */
    public List<Movie> getMoviesByLanguage(String language) {
        if (language == null || language.trim().isEmpty() || language.equalsIgnoreCase("ALL")) {
            return movieRepository.findAll();
        }

        String searchLang = language.trim();
        // Map common codes to full names if needed
        if ("en".equalsIgnoreCase(searchLang)) searchLang = "English";
        else if ("hi".equalsIgnoreCase(searchLang)) searchLang = "Hindi";
        else if ("kn".equalsIgnoreCase(searchLang)) searchLang = "Kannada";

        return movieRepository.findByLanguageIgnoreCase(searchLang);
    }
}
