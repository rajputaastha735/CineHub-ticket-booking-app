// ============================================================================
// FR number(s) implemented here: Admin Actor & Management (UML Actor: Administrator)
// Description: AdminModule handling administrator authentication, adding new cinema movies,
//              scheduling theatre showtimes, and monitoring operational metrics.
// ============================================================================

/*
 * ============================================================================
 * HOW THE ADMIN MODULE WORKS (VIVA EXPLANATION):
 * ----------------------------------------------------------------------------
 * 1. UML ACTOR "ADMINISTRATOR":
 *    - In our SDLC Use Case Diagram, the Administrator is a secondary actor
 *      responsible for catalogue maintenance and auditorium scheduling.
 *    - In the Activity Diagram, the admin adds movies to the database and
 *      schedules showtimes with seat pricing.
 * 
 * 2. AUTHENTICATION & SESSION PERSISTENCE:
 *    - Hard-coded demo credentials: username "admin", password "admin123".
 *    - Upon successful login via POST /api/admin/login, a secure admin token
 *      is saved into localStorage ('adminToken').
 *    - The UI dynamically toggles between the Login Form and the Dashboard.
 * 
 * 3. ADD MOVIE TO CATALOGUE:
 *    - Dispatches POST /api/admin/movies with title, genre, language, format,
 *      rating, duration, poster image, and trailer URL.
 *    - Immediately updates the Movie Catalogue and refreshes the Show scheduling dropdown.
 * 
 * 4. SCHEDULE THEATRE SHOW:
 *    - Dispatches POST /api/admin/shows associating a Movie with a Theatre,
 *      date (YYYY-MM-DD), time (e.g. 07:30 PM), format ("2D" or "3D"),
 *      screen name, and seat price.
 *    - Customers browsing index.html and booking.html immediately see the new show!
 * ============================================================================
 */

/**
 * AdminModule
 * 
 * WHAT IT DOES:
 * Encapsulates all client-side logic for the CinemaHub Administrator portal.
 * 
 * WHY IT IS NEEDED:
 * Fulfills prompt requirement:
 * "Admin: a simple admin.html (hard-coded admin login) to add a movie and add a show.
 * Keep it very small and well commented."
 */
const AdminModule = {

    /**
     * isAdminLoggedIn()
     * Checks if admin token is stored in localStorage.
     */
    isAdminLoggedIn: function() {
        return !!localStorage.getItem('adminToken');
    },

    /**
     * init()
     * Initializes the admin view based on authentication state.
     */
    init: function() {
        console.log(">>> AdminModule: Initialized.");

        const loginSection = document.getElementById('adminLoginSection');
        const dashboardSection = document.getElementById('adminDashboardSection');

        if (this.isAdminLoggedIn()) {
            if (loginSection) loginSection.style.display = 'none';
            if (dashboardSection) dashboardSection.style.display = 'block';

            // Set default date to today in showDateInput
            const dateInput = document.getElementById('showDateInput');
            if (dateInput && !dateInput.value) {
                const today = new Date().toISOString().split('T')[0];
                dateInput.value = today;
                dateInput.min = today;
            }

            // Load dashboard data
            this.loadSummary();
            this.loadMaintenanceStatus(); // NFR5.2: Load maintenance downtime status
            this.loadMoviesDropdown();
            this.loadTheatresDropdown();
            this.loadRecentShows();

        } else {
            if (loginSection) loginSection.style.display = 'block';
            if (dashboardSection) dashboardSection.style.display = 'none';
        }
    },

    /**
     * handleLogin()
     * Validates administrator credentials against POST /api/admin/login.
     */
    handleLogin: function(event) {
        if (event) event.preventDefault();

        const userVal = (document.getElementById('adminUsername').value || '').trim();
        const passVal = (document.getElementById('adminPassword').value || '').trim();

        if (!userVal || !passVal) {
            Common.showToast('Please enter admin username and password', 'error');
            return;
        }

        const btn = document.getElementById('btnAdminLogin');
        if (btn) {
            btn.disabled = true;
            btn.textContent = 'Verifying credentials...';
        }

        Common.apiCall('/api/admin/login', 'POST', { username: userVal, password: passVal })
            .then(function(resp) {
                if (btn) {
                    btn.disabled = false;
                    btn.textContent = 'Log In to Admin Dashboard ➔';
                }

                if (resp && resp.token) {
                    localStorage.setItem('adminToken', resp.token);
                    localStorage.setItem('adminUser', userVal);
                    Common.showToast('Welcome, Administrator! Access granted.', 'success');
                    AdminModule.init();
                } else {
                    Common.showToast('Invalid administrator credentials.', 'error');
                }
            })
            .catch(function(err) {
                if (btn) {
                    btn.disabled = false;
                    btn.textContent = 'Log In to Admin Dashboard ➔';
                }
                const msg = typeof err === 'string' ? err : (err.message || 'Login failed.');
                Common.showToast(msg, 'error');
            });
    },

    /**
     * handleLogout()
     * Clears administrator session and returns to login form.
     */
    handleLogout: function() {
        localStorage.removeItem('adminToken');
        localStorage.removeItem('adminUser');
        Common.showToast('Logged out of Admin Portal.', 'info');
        this.init();
    },

    /**
     * loadSummary()
     * Fetches counts from GET /api/admin/summary.
     */
    loadSummary: function() {
        Common.apiCall('/api/admin/summary')
            .then(function(stats) {
                const elM = document.getElementById('statMovies');
                const elS = document.getElementById('statShows');
                const elT = document.getElementById('statTheatres');
                const elB = document.getElementById('statBookings');

                if (elM) elM.textContent = stats.totalMovies || '0';
                if (elS) elS.textContent = stats.totalShows || '0';
                if (elT) elT.textContent = stats.totalTheatres || '0';
                if (elB) elB.textContent = stats.totalBookings || '0';
            })
            .catch(function(err) {
                console.error("Failed to load admin summary:", err);
            });
    },

    /**
     * loadMoviesDropdown()
     * Fetches movies from GET /api/movies to populate the schedule show form.
     */
    loadMoviesDropdown: function() {
        const select = document.getElementById('showMovieSelect');
        if (!select) return;

        Common.apiCall('/api/movies')
            .then(function(movies) {
                if (!movies || movies.length === 0) {
                    select.innerHTML = '<option value="">No movies available. Add one first!</option>';
                    return;
                }

                let html = '<option value="">-- Choose Movie --</option>';
                movies.forEach(function(m) {
                    html += `<option value="${m.id}">${m.movieName} (${m.language || 'English'} - ${m.formatAvailable || '2D'})</option>`;
                });
                select.innerHTML = html;
            })
            .catch(function(err) {
                console.error("Failed to load movies dropdown:", err);
                select.innerHTML = '<option value="">Error loading movies</option>';
            });
    },

    /**
     * loadTheatresDropdown()
     * Fetches theatres from GET /api/admin/theatres.
     */
    loadTheatresDropdown: function() {
        const select = document.getElementById('showTheatreSelect');
        if (!select) return;

        Common.apiCall('/api/admin/theatres')
            .then(function(theatres) {
                if (!theatres || theatres.length === 0) {
                    select.innerHTML = '<option value="">No theatres registered</option>';
                    return;
                }

                let html = '<option value="">-- Choose Cinema Theatre --</option>';
                theatres.forEach(function(t) {
                    html += `<option value="${t.id}">${t.name} (${t.area || t.location})</option>`;
                });
                select.innerHTML = html;
            })
            .catch(function(err) {
                console.error("Failed to load theatres dropdown:", err);
                select.innerHTML = '<option value="">Error loading theatres</option>';
            });
    },

    /**
     * handleAddMovie()
     * Submits new movie data via POST /api/admin/movies.
     */
    handleAddMovie: function(event) {
        if (event) event.preventDefault();

        const name = (document.getElementById('movieName').value || '').trim();
        const genre = document.getElementById('movieGenre').value;
        const language = document.getElementById('movieLanguage').value;
        const formatAvailable = document.getElementById('movieFormat').value;
        const rating = parseFloat(document.getElementById('movieRating').value) || 4.5;
        const durationMinutes = parseInt(document.getElementById('movieDuration').value, 10) || 150;
        const posterUrl = (document.getElementById('moviePosterUrl').value || '').trim();
        const trailerUrl = (document.getElementById('movieTrailerUrl').value || '').trim();
        const synopsis = (document.getElementById('movieSynopsis').value || '').trim();

        if (!name) {
            Common.showToast('Please enter a movie title', 'error');
            return;
        }

        const moviePayload = {
            movieName: name,
            genre: genre,
            language: language,
            formatAvailable: formatAvailable,
            rating: rating,
            durationMinutes: durationMinutes,
            posterUrl: posterUrl,
            trailerUrl: trailerUrl,
            synopsis: synopsis
        };

        const btn = document.getElementById('btnAddMovieBtn');
        if (btn) {
            btn.disabled = true;
            btn.textContent = 'Saving Movie...';
        }

        Common.apiCall('/api/admin/movies', 'POST', moviePayload)
            .then(function(savedMovie) {
                if (btn) {
                    btn.disabled = false;
                    btn.textContent = '➕ Add Movie to Catalogue';
                }

                Common.showToast(`Movie "${savedMovie.movieName}" added successfully to catalogue!`, 'success');

                // Reset title and synopsis
                document.getElementById('movieName').value = '';
                document.getElementById('movieSynopsis').value = '';

                // Refresh dropdowns and stats
                AdminModule.loadMoviesDropdown();
                AdminModule.loadSummary();
            })
            .catch(function(err) {
                if (btn) {
                    btn.disabled = false;
                    btn.textContent = '➕ Add Movie to Catalogue';
                }
                const msg = typeof err === 'string' ? err : (err.message || 'Failed to add movie.');
                Common.showToast(msg, 'error');
            });
    },

    /**
     * handleAddShow()
     * Submits new show schedule data via POST /api/admin/shows.
     */
    handleAddShow: function(event) {
        if (event) event.preventDefault();

        const movieId = document.getElementById('showMovieSelect').value;
        const theatreId = document.getElementById('showTheatreSelect').value;
        const showDate = document.getElementById('showDateInput').value;
        const showTime = (document.getElementById('showTimeInput').value || '').trim();
        const format = document.getElementById('showFormat').value;
        const pricePerSeat = parseFloat(document.getElementById('showPriceInput').value) || 220.0;
        const screenName = (document.getElementById('showScreenInput').value || '').trim() || 'Screen 1';

        if (!movieId) {
            Common.showToast('Please select a movie for the show', 'error');
            return;
        }
        if (!theatreId) {
            Common.showToast('Please select a theatre', 'error');
            return;
        }
        if (!showDate) {
            Common.showToast('Please select a screening date', 'error');
            return;
        }
        if (!showTime) {
            Common.showToast('Please specify a show time (e.g. 07:30 PM)', 'error');
            return;
        }

        const showPayload = {
            movieId: parseInt(movieId, 10),
            theatreId: parseInt(theatreId, 10),
            showDate: showDate,
            showTime: showTime,
            format: format,
            pricePerSeat: pricePerSeat,
            screenName: screenName
        };

        const btn = document.getElementById('btnAddShowBtn');
        if (btn) {
            btn.disabled = true;
            btn.textContent = 'Scheduling Screening...';
        }

        Common.apiCall('/api/admin/shows', 'POST', showPayload)
            .then(function(savedShow) {
                if (btn) {
                    btn.disabled = false;
                    btn.textContent = '📅 Schedule Theatre Screening';
                }

                Common.showToast(`Show scheduled successfully for ${showDate} at ${showTime}!`, 'success');

                // Refresh shows table and stats
                AdminModule.loadRecentShows();
                AdminModule.loadSummary();
            })
            .catch(function(err) {
                if (btn) {
                    btn.disabled = false;
                    btn.textContent = '📅 Schedule Theatre Screening';
                }
                const msg = typeof err === 'string' ? err : (err.message || 'Failed to schedule show.');
                Common.showToast(msg, 'error');
            });
    },

    /**
     * loadRecentShows()
     * Fetches shows from GET /api/shows to display in the overview table.
     */
    loadRecentShows: function() {
        const container = document.getElementById('recentShowsContainer');
        if (!container) return;

        Common.apiCall('/api/shows')
            .then(function(shows) {
                if (!shows || shows.length === 0) {
                    container.innerHTML = '<p style="color: #6b7280; font-size: 0.9rem;">No active shows scheduled in catalogue.</p>';
                    return;
                }

                // Render table
                let html = `
                    <table style="width: 100%; border-collapse: collapse; font-size: 0.88rem; text-align: left;">
                        <thead>
                            <tr style="background: #f9fafb; border-bottom: 2px solid #e5e7eb;">
                                <th style="padding: 0.75rem 0.5rem;">ID</th>
                                <th style="padding: 0.75rem 0.5rem;">Movie</th>
                                <th style="padding: 0.75rem 0.5rem;">Theatre & Area</th>
                                <th style="padding: 0.75rem 0.5rem;">Screen</th>
                                <th style="padding: 0.75rem 0.5rem;">Date & Time</th>
                                <th style="padding: 0.75rem 0.5rem;">Format</th>
                                <th style="padding: 0.75rem 0.5rem;">Seat Price</th>
                            </tr>
                        </thead>
                        <tbody>
                `;

                shows.forEach(function(s) {
                    const mName = s.movie ? s.movie.movieName : 'Movie #' + (s.movieId || '');
                    const tName = s.theatre ? `${s.theatre.name} (${s.theatre.area || s.theatre.location})` : 'Theatre #' + (s.theatreId || '');
                    const sName = s.screenName || 'Screen 1';
                    const dt = `${s.showDate || 'Today'} • ${s.showTime || ''}`;
                    const fmt = s.format || s.formatType || '2D';
                    const pr = s.pricePerSeat ? 'Rs. ' + s.pricePerSeat : 'Rs. 220';

                    html += `
                        <tr style="border-bottom: 1px solid #f3f4f6;">
                            <td style="padding: 0.65rem 0.5rem; color: #6b7280;">#${s.id}</td>
                            <td style="padding: 0.65rem 0.5rem; font-weight: 700; color: #1f2937;">${mName}</td>
                            <td style="padding: 0.65rem 0.5rem; color: #4b5563;">${tName}</td>
                            <td style="padding: 0.65rem 0.5rem; color: #6b7280;">${sName}</td>
                            <td style="padding: 0.65rem 0.5rem; color: #1f2937; font-weight: 600;">${dt}</td>
                            <td style="padding: 0.65rem 0.5rem;">
                                <span class="badge-format" style="background: ${fmt === '3D' ? '#b91c1c' : '#4b5563'}; color: #fff; padding: 2px 6px; border-radius: 4px; font-size: 0.75rem;">
                                    ${fmt}
                                </span>
                            </td>
                            <td style="padding: 0.65rem 0.5rem; font-weight: 700; color: #059669;">${pr}</td>
                        </tr>
                    `;
                });

                html += '</tbody></table>';
                container.innerHTML = html;
            })
            .catch(function(err) {
                console.error("Failed to load shows table:", err);
                container.innerHTML = '<p style="color: #6b7280; font-size: 0.9rem;">Could not load recent shows.</p>';
            });
    },

    /**
     * loadMaintenanceStatus()
     * Fetches current maintenance downtime state and updates badge/button.
     */
    loadMaintenanceStatus: function() {
        const badge = document.getElementById('maintenanceStatusBadge');
        const btn = document.getElementById('btnToggleMaintenance');
        if (!badge || !btn) return;

        Common.apiCall('/api/admin/maintenance')
            .then(function(data) {
                const isDowntime = (data && data.downtime === true);
                if (isDowntime) {
                    badge.textContent = 'DOWNTIME ACTIVE';
                    badge.style.background = '#fef2f2';
                    badge.style.color = '#dc2626';
                    badge.style.borderColor = '#fca5a5';
                    btn.textContent = 'Deactivate Downtime (Resume Normal)';
                    btn.style.background = '#dc2626';
                    btn.style.color = '#ffffff';
                    btn.style.borderColor = '#b91c1c';
                } else {
                    badge.textContent = 'OPERATIONAL';
                    badge.style.background = '#ecfdf5';
                    badge.style.color = '#047857';
                    badge.style.borderColor = '#a7f3d0';
                    btn.textContent = 'Activate Maintenance Downtime';
                    btn.style.background = 'transparent';
                    btn.style.color = '#b45309';
                    btn.style.borderColor = '#d97706';
                }
            })
            .catch(function(err) {
                console.error("Failed to load maintenance status:", err);
            });
    },

    /**
     * handleToggleMaintenance()
     * Dispatches POST /api/admin/maintenance/toggle to toggle downtime (NFR5.2).
     */
    handleToggleMaintenance: function() {
        const self = this;
        Common.apiCall('/api/admin/maintenance/toggle', 'POST')
            .then(function(res) {
                Common.showToast(res.message || 'Maintenance downtime toggled', res.downtime ? 'error' : 'success');
                self.loadMaintenanceStatus();
            })
            .catch(function(err) {
                Common.showToast('Failed to toggle maintenance: ' + err, 'error');
            });
    }
};

// Bind to DOM ready
document.addEventListener('DOMContentLoaded', function() {
    AdminModule.init();
});

// Expose module globally for inline handlers
window.AdminModule = AdminModule;
