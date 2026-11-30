package com.moviebooking.model;

// ============================================================================
// FR number(s) implemented here: FR4 (Movie Search/Browse), FR8 (2D/3D), FR11 (Language)
// Description: Movie entity storing film details, genre, language, formats and trailer info
//              as defined in the UML Class Diagram.
// ============================================================================

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/*
 * ============================================================================
 * UML CLASS DIAGRAM MAPPING:
 * +-------------------------------------------------------------------------+
 * |                                  MOVIE                                  |
 * +-------------------------------------------------------------------------+
 * | + id: Long                                                              |
 * | + Movie_Name / movieName: String                                        |
 * | + Description / description: String                                     |
 * | + genre: String                                                         |
 * | + language: String                                                      |
 * | + trailerUrl: String                                                    |
 * | + rating: double                                                        |
 * | + posterUrl: String                                                     |
 * +-------------------------------------------------------------------------+
 * | + Display_Trailer() / displayTrailer(): String                          |
 * +-------------------------------------------------------------------------+
 * Associations:
 *  - 1 Movie ---> N (Many) Shows    (Screened across multiplex theatres)
 *  - 1 Movie ---> N (Many) Reviews  (Audience ratings and reviews)
 * ============================================================================
 */
@Entity
@Table(name = "movies")
public class Movie {

    // Primary key identifier
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Film title (matches UML Movie_Name)
    @Column(nullable = false)
    private String movieName;

    // Plot synopsis (matches UML Description)
    @Column(length = 2000)
    private String description;

    // Genre category (Action, Sci-Fi, Drama, Comedy, Animation)
    private String genre;

    // Audio language (FR11: English, Hindi, Kannada, Telugu)
    private String language;

    // Official video trailer link (matches UML Display_Trailer URL)
    private String trailerUrl;

    // Average user rating out of 5 stars (FR12)
    private double rating;

    // High definition poster image link for UI cards
    private String posterUrl;

    /**
     * Default no-argument constructor.
     * WHAT IT DOES: Creates empty Movie object.
     * WHY IT IS NEEDED: Required by JPA specification.
     */
    public Movie() {
    }

    /**
     * Parameterized constructor.
     * WHAT IT DOES: Initializes all movie attributes.
     * WHY IT IS NEEDED: Simplifies populating movie seed records.
     */
    public Movie(String movieName, String description, String genre, String language,
                 String trailerUrl, double rating, String posterUrl) {
        this.movieName = movieName;
        this.description = description;
        this.genre = genre;
        this.language = language;
        this.trailerUrl = trailerUrl;
        this.rating = rating;
        this.posterUrl = posterUrl;
    }

    // ------------------------------------------------------------------------
    // UML Operations
    // ------------------------------------------------------------------------

    /**
     * displayTrailer()
     * WHAT IT DOES: Returns trailer URL for frontend video playback.
     * WHY IT IS NEEDED: Implements Display_Trailer() operation from UML.
     */
    public String displayTrailer() {
        return this.trailerUrl;
    }

    // ------------------------------------------------------------------------
    // Standard Getters and Setters (Plain Java, No Lombok)
    // ------------------------------------------------------------------------

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getMovieName() {
        return movieName;
    }

    public void setMovieName(String movieName) {
        this.movieName = movieName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getGenre() {
        return genre;
    }

    public void setGenre(String genre) {
        this.genre = genre;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public String getTrailerUrl() {
        return trailerUrl;
    }

    public void setTrailerUrl(String trailerUrl) {
        this.trailerUrl = trailerUrl;
    }

    public double getRating() {
        return rating;
    }

    public void setRating(double rating) {
        this.rating = rating;
    }

    public String getPosterUrl() {
        return posterUrl;
    }

    public void setPosterUrl(String posterUrl) {
        this.posterUrl = posterUrl;
    }
}
