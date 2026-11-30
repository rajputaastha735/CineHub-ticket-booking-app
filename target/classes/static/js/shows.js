// ============================================================================
// FR number(s) implemented here: FR6 (Show Time Selection), FR8 (2D/3D Format), FR3 (Location)
// Description: ShowsModule managing 3-day date picker, 2D/3D format toggles, theatre grouping,
//              disabling past showtimes today, and session storage transition to seat booking.
// ============================================================================

/*
 * ============================================================================
 * HOW FR6 & FR8 WORK (VIVA EXPLANATION):
 * ----------------------------------------------------------------------------
 * 1. 3-DAY DATE PICKER (FR6):
 *    - Dynamically generates dates for Today, Tomorrow, and Day After Tomorrow
 *      using standard JavaScript Date methods.
 *    - Allows users to view screenings across any of the next 3 days.
 * 
 * 2. 2D & 3D FORMAT TOGGLE (FR8):
 *    - Users can toggle between "All Formats", "2D Format", and "3D RealD".
 *    - Filters the backend query GET /api/shows?format=2D or 3D.
 * 
 * 3. DISABLING PAST SHOWTIMES TODAY (FR6):
 *    - For screenings scheduled TODAY, the module parses the 12-hour AM/PM time
 *      (e.g., "10:00 AM", "01:30 PM", "06:30 PM", "09:45 PM") into minutes since midnight.
 *    - If the showtime is earlier than the user's current clock time, the button is
 *      marked disabled with grey styling and tooltip "Show time has passed".
 *    - For future dates (tomorrow or day after), all showtimes remain available.
 * 
 * 4. SELECTION & SESSION STORAGE TRANSITION:
 *    - Clicking an active showtime button stores showId into browser sessionStorage
 *      ('selectedShowId') and navigates to the visual seat map on booking.html.
 * ============================================================================
 */

/**
 * ShowsModule
 * 
 * WHAT IT DOES:
 * Controls date selection, 2D/3D format filtering, theatre showtime grouping,
 * and past time validation.
 * 
 * WHY IT IS NEEDED:
 * Fulfills Functional Requirements FR6 and FR8.
 */
const ShowsModule = {

    currentMovieId: null,
    selectedDate: '',      // YYYY-MM-DD
    selectedFormat: 'ALL', // 'ALL', '2D', '3D'
    selectedShowId: null,

    /**
     * getNextThreeDays()
     * 
     * WHAT IT DOES:
     * Computes the next 3 days starting from today in YYYY-MM-DD format.
     * Returns an array of day descriptors for rendering date pill buttons.
     * 
     * WHY IT IS NEEDED:
     * Fulfills 3-day screening schedule requirement.
     */
    getNextThreeDays: function() {
        const days = [];
        const monthNames = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];
        const dayNames = ["Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"];

        for (let i = 0; i < 3; i++) {
            const d = new Date();
            d.setDate(d.getDate() + i);

            const year = d.getFullYear();
            const month = String(d.getMonth() + 1).padStart(2, '0');
            const dayNum = String(d.getDate()).padStart(2, '0');
            const dateStr = `${year}-${month}-${dayNum}`;

            let dayLabel = dayNames[d.getDay()];
            if (i === 0) dayLabel = "Today";
            if (i === 1) dayLabel = "Tomorrow";

            const dateLabel = `${d.getDate()} ${monthNames[d.getMonth()]}`;

            days.push({
                dateStr: dateStr,
                dayLabel: dayLabel,
                dateLabel: dateLabel
            });
        }

        return days;
    },

    /**
     * isPastShowTimeToday()
     * 
     * WHAT IT DOES:
     * Checks if a showtime has already passed based on the current local device time.
     * Only applies if the show date is TODAY.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR6 requirement: "Past show times today should be disabled."
     * 
     * @param {string} showDateStr Format "YYYY-MM-DD"
     * @param {string} showTimeStr Format "10:00 AM", "01:30 PM", etc.
     * @returns {boolean} true if time has elapsed, false otherwise
     */
    isPastShowTimeToday: function(showDateStr, showTimeStr) {
        if (!showDateStr || !showTimeStr) return false;

        const now = new Date();
        const year = now.getFullYear();
        const month = String(now.getMonth() + 1).padStart(2, '0');
        const day = String(now.getDate()).padStart(2, '0');
        const todayStr = `${year}-${month}-${day}`;

        // If the screening is NOT today (i.e. tomorrow or day after), it cannot be in the past
        if (showDateStr !== todayStr) {
            return false;
        }

        // Parse time string (e.g. "01:30 PM")
        const parts = showTimeStr.trim().split(' ');
        if (parts.length < 2) return false;

        const timeParts = parts[0].split(':');
        let hours = parseInt(timeParts[0], 10);
        const minutes = parseInt(timeParts[1], 10);
        const meridian = parts[1].toUpperCase();

        // Convert 12-hour AM/PM to 24-hour total minutes
        if (meridian === 'PM' && hours < 12) {
            hours += 12;
        } else if (meridian === 'AM' && hours === 12) {
            hours = 0;
        }

        const showMinutesTotal = (hours * 60) + minutes;
        const currentMinutesTotal = (now.getHours() * 60) + now.getMinutes();

        // If current time is greater than or equal to showtime, it has passed
        return showMinutesTotal <= currentMinutesTotal;
    },

    /**
     * loadShowsForMovie()
     * 
     * WHAT IT DOES:
     * Renders the 3-day date picker, 2D/3D format selector, fetches shows from
     * GET /api/shows?movieId=&area=&format=&date=, groups them by theatre,
     * and handles showtime click navigation.
     * 
     * WHY IT IS NEEDED:
     * Main entry point called by movie.html and booking.html.
     */
    loadShowsForMovie: function(movieId, containerId, onShowSelectedCallback) {
        this.currentMovieId = movieId;
        const container = document.getElementById(containerId);
        if (!container) return;

        // Initialize default date to Today if not set
        const nextThreeDays = this.getNextThreeDays();
        if (!this.selectedDate) {
            this.selectedDate = nextThreeDays[0].dateStr;
        }

        // Selected area from localStorage (FR3)
        const area = localStorage.getItem('selectedLocation') || 
                     localStorage.getItem('selectedCity') || 
                     'Bengaluru';

        // Render Controls Header (Date Selector + 2D/3D Toggle)
        let controlsHtml = `
            <div style="background: #ffffff; border: 1px solid #e5e7eb; border-radius: var(--radius-md); padding: 1.25rem; margin-bottom: 1.5rem; box-shadow: var(--shadow-sm);">
                
                <!-- Date Selector (FR6: Next 3 Days) -->
                <div style="margin-bottom: 1rem;">
                    <div style="font-size: 0.88rem; font-weight: 700; color: #374151; margin-bottom: 0.5rem; display: flex; align-items: center; gap: 0.4rem;">
                        <span>📅</span>
                        <span data-i18n="label_select_date">Select Date:</span>
                    </div>
                    <div class="date-selector-bar" id="dateSelectorBar">
                        ${nextThreeDays.map(d => `
                            <button type="button" class="date-pill ${d.dateStr === this.selectedDate ? 'active' : ''}" 
                                    data-date="${d.dateStr}">
                                <span class="date-pill-day">${d.dayLabel}</span>
                                <span class="date-pill-date">${d.dateLabel}</span>
                            </button>
                        `).join('')}
                    </div>
                </div>

                <!-- 2D / 3D Format Toggle (FR8) & Area Indicator -->
                <div style="display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 1rem; border-top: 1px solid #f3f4f6; padding-top: 0.85rem;">
                    <div>
                        <span data-i18n="label_select_format" style="font-size: 0.85rem; font-weight: 700; color: #374151; margin-right: 0.5rem;">
                            🎬 Format (FR8):
                        </span>
                        <div class="format-toggle-bar">
                            <button type="button" class="format-btn ${this.selectedFormat === 'ALL' ? 'active' : ''}" data-format="ALL">All</button>
                            <button type="button" class="format-btn ${this.selectedFormat === '2D' ? 'active' : ''}" data-format="2D">2D</button>
                            <button type="button" class="format-btn ${this.selectedFormat === '3D' ? 'active' : ''}" data-format="3D">3D RealD</button>
                        </div>
                    </div>

                    <!-- Area Filter Indicator -->
                    <div style="font-size: 0.85rem; color: #6b7280;">
                        <span>📍 Theatres in: </span>
                        <strong style="color: var(--primary-red);">${area}</strong>
                    </div>
                </div>
            </div>

            <!-- Shows List Placeholder -->
            <div id="theatreShowsList">
                <p style="text-align: center; color: #6b7280; padding: 2rem;">Loading scheduled screenings...</p>
            </div>
        `;

        container.innerHTML = controlsHtml;

        // Bind Date and Format buttons
        this.bindFilterControls(containerId, onShowSelectedCallback);

        // Fetch and display the shows for current filters
        this.fetchAndRenderShows(containerId, onShowSelectedCallback);
    },

    /**
     * bindFilterControls()
     * WHAT IT DOES: Attaches click listeners to date pills and format toggle buttons.
     */
    bindFilterControls: function(containerId, onShowSelectedCallback) {
        // Date pills click
        const dateButtons = document.querySelectorAll('#dateSelectorBar .date-pill');
        dateButtons.forEach(btn => {
            btn.addEventListener('click', (e) => {
                dateButtons.forEach(b => b.classList.remove('active'));
                const target = e.currentTarget;
                target.classList.add('active');
                this.selectedDate = target.getAttribute('data-date');
                this.fetchAndRenderShows(containerId, onShowSelectedCallback);
            });
        });

        // Format toggle click (FR8: "2D", "3D", "ALL")
        const formatButtons = document.querySelectorAll('.format-toggle-bar .format-btn');
        formatButtons.forEach(btn => {
            btn.addEventListener('click', (e) => {
                formatButtons.forEach(b => b.classList.remove('active'));
                const target = e.currentTarget;
                target.classList.add('active');
                this.selectedFormat = target.getAttribute('data-format');
                this.fetchAndRenderShows(containerId, onShowSelectedCallback);
            });
        });
    },

    /**
     * fetchAndRenderShows()
     * 
     * WHAT IT DOES:
     * Calls GET /api/shows?movieId=&area=&format=&date=, groups shows by theatre,
     * disables past showtimes today, and renders interactive time buttons.
     */
    fetchAndRenderShows: function(containerId, onShowSelectedCallback) {
        const listContainer = document.getElementById('theatreShowsList');
        if (!listContainer) return;

        listContainer.innerHTML = Common.renderSpinner ? Common.renderSpinner('Loading scheduled screenings...') : '<p style="text-align: center; color: #6b7280; padding: 2rem;">Loading scheduled screenings...</p>';

        const area = localStorage.getItem('selectedLocation') || 
                     localStorage.getItem('selectedCity') || 
                     'Bengaluru';

        // Construct backend endpoint query string
        let url = `/api/shows?movieId=${encodeURIComponent(this.currentMovieId)}`;
        if (area && area !== 'ALL' && area !== 'Bengaluru') {
            url += `&area=${encodeURIComponent(area)}`;
        }
        if (this.selectedFormat && this.selectedFormat !== 'ALL') {
            url += `&format=${encodeURIComponent(this.selectedFormat)}`;
        }
        if (this.selectedDate) {
            url += `&date=${encodeURIComponent(this.selectedDate)}`;
        }

        Common.apiCall(url)
            .then((shows) => {
                if (!shows || shows.length === 0) {
                    const fmtStr = this.selectedFormat !== 'ALL' ? this.selectedFormat : '';
                    listContainer.innerHTML = Common.renderEmptyState ?
                        Common.renderEmptyState(
                            '🎭',
                            'No Screenings Found',
                            `No ${fmtStr} shows scheduled in <strong>${area}</strong> for this date. Try picking another date above, switching to "All Formats", or changing your area in the header.`
                        ) :
                        `
                        <div class="empty-state">
                            <div class="empty-state-icon">🎭</div>
                            <h4 class="empty-state-title">No Screenings Found</h4>
                            <p class="empty-state-desc">No shows scheduled in ${area} for this date.</p>
                        </div>
                    `;
                    return;
                }

                // Group shows by Theatre name using simple loop
                const theatreMap = {};
                for (let i = 0; i < shows.length; i++) {
                    const s = shows[i];
                    const tName = s.theatre.name;
                    if (!theatreMap[tName]) {
                        theatreMap[tName] = {
                            theatre: s.theatre,
                            shows: []
                        };
                    }
                    theatreMap[tName].shows.push(s);
                }

                // Build HTML for each Theatre and its Show Times
                let html = '';
                for (let tName in theatreMap) {
                    const group = theatreMap[tName];

                    html += `
                        <div class="theatre-card">
                            <!-- Theatre Info Header -->
                            <div style="display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 1rem; flex-wrap: wrap; gap: 0.5rem; border-bottom: 1px solid #f3f4f6; padding-bottom: 0.75rem;">
                                <div>
                                    <h3 style="color: var(--primary-red); font-size: 1.2rem; font-weight: 800; margin-bottom: 0.2rem;">
                                        🏛️ ${group.theatre.name}
                                    </h3>
                                    <span style="font-size: 0.85rem; color: #6b7280;">
                                        📍 ${group.theatre.location}
                                    </span>
                                </div>
                                <span style="font-size: 0.8rem; background: #ecfdf5; color: #065f46; border: 1px solid #a7f3d0; padding: 0.25rem 0.65rem; border-radius: var(--radius-sm); font-weight: 700;">
                                    ✓ M-Ticket & F&B Available
                                </span>
                            </div>

                            <!-- Show Time Buttons (FR6) with 2D/3D (FR8) and Past Time Check -->
                            <div style="display: flex; gap: 0.85rem; flex-wrap: wrap; align-items: center;">
                    `;

                    for (let j = 0; j < group.shows.length; j++) {
                        const s = group.shows[j];

                        // FR6 requirement: "Past show times today should be disabled"
                        const isPast = this.isPastShowTimeToday(s.showDate, s.showTime);
                        const isSelected = (this.selectedShowId && Number(this.selectedShowId) === Number(s.id));

                        if (isPast) {
                            // Disabled button for elapsed show time
                            html += `
                                <button type="button" 
                                        class="show-time-btn disabled" 
                                        disabled 
                                        title="Show time has already passed today (${s.showTime})">
                                    <div style="font-size: 1rem; text-decoration: line-through;">${s.showTime}</div>
                                    <div style="font-size: 0.75rem; color: #9ca3af; margin-top: 2px;">
                                        ${s.format} • Past
                                    </div>
                                </button>
                            `;
                        } else {
                            // Active clickable button for available show time
                            html += `
                                <button type="button" 
                                        class="show-time-btn ${isSelected ? 'active' : ''}" 
                                        data-show-id="${s.id}" 
                                        title="Click to select ${s.showTime} (${s.format})">
                                    <div style="font-size: 1rem; font-weight: 800;">${s.showTime}</div>
                                    <div style="font-size: 0.78rem; font-weight: 600; opacity: 0.95; margin-top: 2px;">
                                        <span class="badge-format" style="background: ${s.format === '3D' ? '#b91c1c' : '#4b5563'}; color: #fff; padding: 1px 5px; border-radius: 3px; font-size: 0.7rem;">${s.format}</span>
                                        • Rs. ${s.pricePerSeat}
                                    </div>
                                </button>
                            `;
                        }
                    }

                    html += `
                            </div>
                        </div>
                    `;
                }

                listContainer.innerHTML = html;

                // Bind click events on active show buttons
                this.bindShowTimeButtons(listContainer, onShowSelectedCallback);

                // Apply translations to shows interface (FR11)
                if (window.LanguageModule) {
                    window.LanguageModule.applyLanguage();
                }
            })
            .catch((err) => {
                console.error("Error fetching shows:", err);
                listContainer.innerHTML = '<p style="color: red; text-align: center; padding: 2rem;">Could not load screening times from server.</p>';
            });
    },

    /**
     * bindShowTimeButtons()
     * 
     * WHAT IT DOES:
     * Attaches click handlers to active showtime buttons.
     * When selected:
     *  - Stores showId into sessionStorage ('selectedShowId').
     *  - If on movie.html: navigates to booking.html?movieId=&showId= (Seat Page).
     *  - If on booking.html: highlights the button and calls callback to load the seat map.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR6 requirement:
     * "Selecting a show stores showId in sessionStorage and goes to the seat page."
     */
    bindShowTimeButtons: function(container, onShowSelectedCallback) {
        const buttons = container.querySelectorAll('.show-time-btn:not(:disabled)');

        buttons.forEach(btn => {
            btn.addEventListener('click', (e) => {
                const targetBtn = e.currentTarget;
                const showId = targetBtn.getAttribute('data-show-id');
                this.selectedShowId = showId;

                // Prompt requirement: "Selecting a show stores showId in sessionStorage and goes to the seat page"
                sessionStorage.setItem('selectedShowId', showId);

                // Update active button state visually
                container.querySelectorAll('.show-time-btn').forEach(b => b.classList.remove('active'));
                targetBtn.classList.add('active');

                // If callback is provided (e.g. on booking.html seat map loader), invoke it
                if (onShowSelectedCallback) {
                    onShowSelectedCallback(showId);
                } else {
                    // Otherwise on movie.html, navigate to booking.html (Seat selection page)
                    Common.showToast('Show time selected! Loading auditorium seats...', 'success');
                    setTimeout(() => {
                        window.location.href = `booking.html?movieId=${this.currentMovieId}&showId=${showId}`;
                    }, 500);
                }
            });
        });

        // If a callback exists and a show is already pre-selected, trigger it
        if (onShowSelectedCallback && this.selectedShowId) {
            onShowSelectedCallback(this.selectedShowId);
        }
    }
};

// Export to window
window.ShowsModule = ShowsModule;
