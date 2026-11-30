// ============================================================================
// FR number(s) implemented here: FR4 (Movie Search & Browse), FR8 (2D/3D), FR11 (Language)
// Description: MoviesModule handling movie catalogue browsing, live search bar with
//              300ms debounce delay, responsive card rendering, and empty search state.
// ============================================================================

/*
 * ============================================================================
 * HOW FR4 WORKS (VIVA EXPLANATION):
 * ----------------------------------------------------------------------------
 * 1. TWO MODES OF USER DISCOVERY:
 *    a) SCROLLING: On initial page load (or when the search bar is cleared), all
 *       8 movies are retrieved via GET /api/movies and rendered in a responsive CSS
 *       grid (repeat(auto-fill, minmax(260px, 1fr))) so users can smoothly scroll.
 *    b) SEARCH BAR: Users can search for a movie either by its TITLE (e.g., "Kantara",
 *       "Interstellar") or by its GENRE (e.g., "Action", "Sci-Fi", "Comedy").
 * 
 * 2. 300ms DEBOUNCING MECHANISM:
 *    - In JavaScript, typing fires an 'input' event on every single keystroke.
 *    - To avoid flooding the backend with unnecessary HTTP requests, we implement
 *      a 300ms debounce timer (setTimeout & clearTimeout).
 *    - When the user pauses typing for 300ms, the API request GET /api/movies/search?q=...
 *      is executed. This satisfies Performance NFR2 and creates a smooth UI.
 * 
 * 3. RESPONSIVE MOVIE CARDS & EMPTY STATE:
 *    - Each card displays: poster image with fallback placeholder, movie title,
 *      genre badge, rating score, and a prominent "Book Now" button.
 *    - When no movies match, a friendly "No movies found" card is displayed
 *      with a button to reset and view all movies.
 * ============================================================================
 */

/**
 * MoviesModule
 * 
 * WHAT IT DOES:
 * Powers the movie browsing and live search experience on index.html.
 * 
 * WHY IT IS NEEDED:
 * Fulfills Functional Requirement FR4.
 */
const MoviesModule = {

    // Active search keyword
    currentSearch: '',

    // 300ms debounce timer handle
    debounceTimer: null,

    /**
     * init()
     * WHAT IT DOES: Initializes event listeners and loads the initial movie catalog.
     */
    init: function() {
        console.log(">>> MoviesModule: Initialized for FR4 (Movie Search & Browse).");

        // Check if a search query was passed via URL parameter (?search=...)
        const params = new URLSearchParams(window.location.search);
        if (params.has('search')) {
            this.currentSearch = params.get('search');
            const homeInput = document.getElementById('homeMovieSearchInput');
            const headerInput = document.getElementById('headerSearchInput');
            if (homeInput) homeInput.value = this.currentSearch;
            if (headerInput) headerInput.value = this.currentSearch;
        }

        this.bindEvents();

        // Load initial catalog (either matching URL query or full scrolling list)
        if (this.currentSearch) {
            this.searchMovies(this.currentSearch);
        } else {
            this.loadAllMovies();
        }
    },

    /**
     * bindEvents()
     * 
     * WHAT IT DOES:
     * Attaches input event listeners with 300ms debounce delay to the search bars.
     * Also listens for location and language preference updates.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR4 prompt requirement:
     * "a search bar that filters as the user types (with a small 300ms delay)"
     */
    bindEvents: function() {
        const homeInput = document.getElementById('homeMovieSearchInput');
        const headerInput = document.getElementById('headerSearchInput');

        // Helper function to attach 300ms debounced input handler
        const attachDebouncedSearch = (inputElem) => {
            if (!inputElem) return;

            inputElem.addEventListener('input', (e) => {
                const query = e.target.value.trim();

                // Clear previous pending timer
                clearTimeout(this.debounceTimer);

                // Set new timer for 300ms delay (debouncing)
                this.debounceTimer = setTimeout(() => {
                    this.currentSearch = query;

                    // Sync both search inputs if both exist on page
                    if (homeInput && homeInput !== inputElem) homeInput.value = query;
                    if (headerInput && headerInput !== inputElem) headerInput.value = query;

                    this.searchMovies(query);
                }, 300);
            });
        };

        attachDebouncedSearch(homeInput);
        attachDebouncedSearch(headerInput);

        // Listen for language filter change from header (FR11)
        window.addEventListener('languageChanged', () => {
            this.searchMovies(this.currentSearch);
        });

        // Listen for location filter change from header (FR3)
        window.addEventListener('locationChanged', () => {
            this.searchMovies(this.currentSearch);
        });
    },

    /**
     * loadAllMovies()
     * 
     * WHAT IT DOES:
     * Fetches all movies from GET /api/movies and renders them in the grid for scrolling.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR4 requirement: "the user can find movies by scrolling".
     */
    loadAllMovies: function() {
        const grid = document.getElementById('movieGrid');
        const countSpan = document.getElementById('moviesCount');

        if (grid) {
            grid.innerHTML = Common.renderSpinner ? Common.renderSpinner('Loading cinema movies...') : '<div class="spinner-container"><div class="cinema-spinner"></div><p>Loading cinema movies...</p></div>';
        }

        // Call backend endpoint GET /api/movies (all movies)
        Common.apiCall('/api/movies')
            .then((movies) => {
                if (countSpan) {
                    countSpan.textContent = movies.length + ' movies available';
                }
                this.renderGrid(movies, '');
            })
            .catch((err) => {
                console.error("Error loading all movies:", err);
                if (grid) {
                    grid.innerHTML = Common.renderEmptyState ? Common.renderEmptyState('⚠️', 'Connection Error', 'Could not load movies from server. Please verify the server is running.', '<button class="btn-red" onclick="MoviesModule.loadAllMovies()">Retry</button>') : '<p style="color: red; text-align: center; grid-column: 1/-1;">Could not load movies from server.</p>';
                }
            });
    },

    /**
     * searchMovies()
     * 
     * WHAT IT DOES:
     * Calls GET /api/movies/search?q=... to find movies matching title or genre.
     * If query is empty, falls back to loadAllMovies() for scrolling.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR4 requirement:
     * "GET /api/movies/search?q=... (match movie name or genre, case-insensitive)."
     * 
     * @param {string} query Search keyword
     */
    searchMovies: function(query) {
        // If search box is empty, show all movies for scrolling
        if (!query || !query.trim()) {
            this.loadAllMovies();
            return;
        }

        const cleanQuery = query.trim();
        const grid = document.getElementById('movieGrid');
        const countSpan = document.getElementById('moviesCount');

        if (grid) {
            grid.innerHTML = Common.renderSpinner ? Common.renderSpinner('Searching movies...') : '<div class="spinner-container"><div class="cinema-spinner"></div><p>Searching movies...</p></div>';
        }

        // Call backend search endpoint: GET /api/movies/search?q=...
        Common.apiCall('/api/movies/search?q=' + encodeURIComponent(cleanQuery))
            .then((movies) => {
                if (countSpan) {
                    countSpan.textContent = movies.length === 1 ? '1 movie found' : movies.length + ' movies found';
                }
                this.renderGrid(movies, cleanQuery);
            })
            .catch((err) => {
                console.error("Search API error:", err);
                if (grid) {
                    grid.innerHTML = Common.renderEmptyState ? Common.renderEmptyState('⚠️', 'Search Failed', 'Could not complete search request. Please try again.', '<button class="btn-red" onclick="MoviesModule.resetSearch()">View All</button>') : '<p style="color: red; text-align: center; grid-column: 1/-1;">Search failed. Please try again.</p>';
                }
            });
    },

    /**
     * renderGrid()
     * 
     * WHAT IT DOES:
     * Renders responsive movie cards into #movieGrid.
     * If movies array is empty, renders a clean "No movies found" message.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR4 prompt requirements:
     * "responsive grid of movie cards with poster placeholder, name, genre, rating
     * and 'Book Now' button. Show a 'No movies found' message when empty."
     * 
     * @param {Array} movies List of Movie objects
     * @param {string} query Search keyword (if any)
     */
    renderGrid: function(movies, query) {
        const grid = document.getElementById('movieGrid');
        if (!grid) return;

        // Empty Search Results State (FR4 requirement: "Show a 'No movies found' message when empty")
        if (!movies || movies.length === 0) {
            const queryMsg = query ? `for "<strong>${query}</strong>"` : '';
            grid.innerHTML = Common.renderEmptyState ? 
                Common.renderEmptyState(
                    '🎬',
                    'No Movies Found',
                    `No cinema movies matched your current criteria ${queryMsg}. Try browsing our popular lineup or resetting filters.`,
                    '<button type="button" class="btn-red" onclick="MoviesModule.resetSearch()">View All Movies</button>'
                ) :
                `
                <div class="empty-state">
                    <div class="empty-state-icon">🔍</div>
                    <h3 class="empty-state-title">No movies found</h3>
                    <p class="empty-state-desc">No movies matched your search for "${query || ''}".</p>
                    <button type="button" class="btn-red" onclick="MoviesModule.resetSearch()">View All Movies</button>
                </div>
            `;
            return;
        }

        // Default poster fallback placeholder SVG for movies without image
        const defaultPoster = "https://images.unsplash.com/photo-1489599849927-2ee91cede3ba?w=600&auto=format&fit=crop&q=80";

        // Build responsive cards HTML
        let html = '';
        for (let i = 0; i < movies.length; i++) {
            const m = movies[i];
            const poster = m.posterUrl ? m.posterUrl : defaultPoster;
            const rating = m.rating ? m.rating : '4.5';
            const genre = m.genre ? m.genre : 'Drama';
            const lang = m.language ? m.language : 'English';
            const desc = m.description ? m.description : 'A gripping cinematic experience playing now at multiplexes near you.';

            html += `
                <div class="movie-card">
                    <!-- Poster Box with Fallback Placeholder -->
                    <div class="poster-box">
                        <img src="${poster}" alt="${m.movieName}" 
                             loading="lazy"
                             onerror="this.onerror=null; this.src='${defaultPoster}';">
                        <!-- Rating Badge -->
                        <div class="badge-tag tag-rating">⭐ ${rating} / 5</div>
                        <!-- Language Badge -->
                        <div class="badge-tag tag-lang">${lang}</div>
                    </div>

                    <!-- Card Body -->
                    <div class="card-info" style="padding: 1.25rem; display: flex; flex-direction: column; flex-grow: 1;">
                        <h3 class="movie-title" style="font-size: 1.15rem; font-weight: 800; margin-bottom: 0.35rem; color: #111827;">
                            ${m.movieName}
                        </h3>

                        <!-- Genre & Meta -->
                        <div class="movie-meta-text" style="font-size: 0.85rem; color: #6b7280; margin-bottom: 0.65rem; font-weight: 600;">
                            <span>🎬 ${genre}</span>
                        </div>

                        <!-- Synopsis preview -->
                        <p class="movie-desc-text" style="font-size: 0.86rem; color: #4b5563; line-height: 1.5; margin-bottom: 1.25rem; flex-grow: 1; display: -webkit-box; -webkit-line-clamp: 3; -webkit-box-orient: vertical; overflow: hidden;">
                            ${desc}
                        </p>

                        <!-- Action Buttons: Details and "Book Now" -->
                        <div class="card-btn-row" style="display: flex; gap: 0.5rem; margin-top: auto;">
                            <a href="movie.html?id=${m.id}" class="btn-outline-red" 
                               style="padding: 0.55rem 0.75rem; font-size: 0.85rem; text-align: center; flex: 1;" 
                               title="View Trailer & Showtimes">
                                Details
                            </a>
                            <a href="booking.html?movieId=${m.id}" class="btn-red" 
                               style="padding: 0.55rem 0.75rem; font-size: 0.85rem; text-align: center; flex: 1.3;" 
                               title="Book Tickets (FR4)">
                                ${window.LanguageModule ? window.LanguageModule.translate('btn_book_now') : 'Book Now'}
                            </a>
                        </div>
                    </div>
                </div>
            `;
        }

        grid.innerHTML = html;
    },

    /**
     * resetSearch()
     * WHAT IT DOES: Clears the search inputs and reloads the full scrolling movie catalog.
     */
    resetSearch: function() {
        this.currentSearch = '';
        const homeInput = document.getElementById('homeMovieSearchInput');
        const headerInput = document.getElementById('headerSearchInput');
        if (homeInput) homeInput.value = '';
        if (headerInput) headerInput.value = '';
        this.loadAllMovies();
    }
};

// Auto-initialize when DOM is loaded
document.addEventListener('DOMContentLoaded', function() {
    MoviesModule.init();
});

// Export to global window
window.MoviesModule = MoviesModule;
