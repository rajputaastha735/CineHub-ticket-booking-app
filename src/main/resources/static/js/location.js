// ============================================================================
// FR number(s) implemented here: FR3 (Manual and Live Location Selection)
// Description: LocationModule provides manual area selection (search/dropdown)
//              and live geolocation using navigator.geolocation with a simple
//              Euclidean distance formula to match the nearest cinema theatre.
// ============================================================================

/*
 * ============================================================================
 * HOW FR3 WORKS (VIVA EXPLANATION):
 * ----------------------------------------------------------------------------
 * 1. User clicks the Location button in the top navigation header.
 * 2. A small, clean modal opens presenting two options:
 *      (a) "Use my live location" button using browser navigator.geolocation.
 *      (b) Text search filter and dropdown list of supported cinema areas and cities.
 * 
 * 3. LIVE GEOLOCATION DISTANCE FORMULA (Euclidean 2D Approximation):
 *    Distance d = Math.sqrt(Math.pow(userLat - theatreLat, 2) + Math.pow(userLng - theatreLng, 2))
 *    - WHY THIS FORMULA IS CHOSEN:
 *      For local points within the same metropolitan city (Bengaluru radius ~30 km),
 *      the curvature of the Earth has virtually no impact on relative distances.
 *      The Pythagorean Euclidean formula computes straight-line distance on coordinates
 *      instantly and reliably identifies the closest theatre (Koramangala, Indiranagar,
 *      Whitefield, or Jayanagar) without requiring spherical trigonometry (Haversine).
 * 
 * 4. FRIENDLY PERMISSION DENIAL HANDLING:
 *    If the user denies geolocation permission (error code 1), the system catches it
 *    gracefully and shows a friendly message: "Location access was denied. No problem!
 *    Please select your area or city manually from the list below."
 * 
 * 5. PERSISTENCE & DYNAMIC FILTERING:
 *    The selected location is stored in localStorage ('selectedLocation') and
 *    displayed directly in the header (e.g. "📍 Koramangala").
 *    A 'locationChanged' event is dispatched so movie and theatre schedules update.
 * ============================================================================
 */

/**
 * LocationModule
 * 
 * WHAT IT DOES:
 * Controls the location selection modal, live GPS resolution, and local storage persistence.
 * 
 * WHY IT IS NEEDED:
 * Fulfills Functional Requirement FR3.
 */
const LocationModule = {

    // Bengaluru theatre areas with exact coordinates and multiplex names
    theatreAreas: [
        { name: "Koramangala", lat: 12.9352, lng: 77.6245, theatre: "PVR Forum Mall - Koramangala" },
        { name: "Indiranagar", lat: 12.9784, lng: 77.6408, theatre: "INOX Lido - Indiranagar" },
        { name: "Whitefield",  lat: 12.9698, lng: 77.7499, theatre: "Cinepolis Forum Shantiniketan - Whitefield" },
        { name: "Jayanagar",   lat: 12.9308, lng: 77.5838, theatre: "PVR Vega City - Jayanagar" }
    ],

    // Cached list of all areas fetched from backend GET /api/locations
    allLocations: [],

    /**
     * init()
     * WHAT IT DOES: Initializes the location display and listeners on page load.
     */
    init: function() {
        console.log(">>> LocationModule: Initialized for FR3.");
        this.updateHeaderDisplay();
        this.fetchLocations();
    },

    /**
     * getCurrentLocation()
     * WHAT IT DOES: Returns currently selected location from localStorage, or defaults to "Koramangala".
     */
    getCurrentLocation: function() {
        return localStorage.getItem('selectedLocation') || 
               localStorage.getItem('selectedCity') || 
               'Koramangala';
    },

    /**
     * updateHeaderDisplay()
     * WHAT IT DOES: Updates the text in the header location button to show the selected area.
     */
    updateHeaderDisplay: function() {
        const label = document.getElementById('headerCurrentLocationLabel');
        if (label) {
            label.textContent = this.getCurrentLocation();
        }
    },

    /**
     * fetchLocations()
     * WHAT IT DOES: Fetches list of areas from backend endpoint GET /api/locations.
     */
    fetchLocations: function() {
        Common.apiCall('/api/locations')
            .then((data) => {
                if (Array.isArray(data)) {
                    this.allLocations = data;
                }
            })
            .catch(() => {
                // Fallback default list if offline
                this.allLocations = ["Koramangala", "Indiranagar", "Whitefield", "Jayanagar", "Bengaluru", "Mumbai", "Delhi", "Hyderabad"];
            });
    },

    /**
     * openLocationModal()
     * 
     * WHAT IT DOES:
     * Injects and displays the location modal with:
     *  (a) "Use my live location" button.
     *  (b) Search input and dropdown/tags for manual selection.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR3 prompt requirement:
     * "in the header add a location button opening a small modal with
     * (a) a dropdown/text search of cities and areas and
     * (b) a 'Use my live location' button using navigator.geolocation."
     */
    openLocationModal: function() {
        // Remove existing modal if any
        this.closeLocationModal();

        const currentLocation = this.getCurrentLocation();
        const locationsToRender = this.allLocations.length > 0 ? 
            this.allLocations : 
            ["Koramangala", "Indiranagar", "Whitefield", "Jayanagar", "Bengaluru", "Mumbai", "Delhi", "Hyderabad"];

        // Build modal HTML
        const modalBackdrop = document.createElement('div');
        modalBackdrop.id = 'locationModalBackdrop';
        modalBackdrop.className = 'modal-backdrop';

        modalBackdrop.innerHTML = `
            <div class="modal-card" role="dialog" aria-modal="true">
                <!-- Modal Header -->
                <div class="modal-header">
                    <h3>📍 Select Location (FR3)</h3>
                    <button class="modal-close-btn" id="btnCloseLocationModal" title="Close modal">&times;</button>
                </div>

                <!-- Modal Body -->
                <div class="modal-body">
                    
                    <!-- (b) Use My Live Location Button (FR3) -->
                    <button type="button" id="btnModalUseLiveGps" class="btn-live-gps">
                        <span>📡</span>
                        <span data-i18n="btn_use_live_location">Use my live location (GPS)</span>
                    </button>

                    <!-- Feedback message container (Permission denied / success status) -->
                    <div id="locationModalNotice" class="location-notice"></div>

                    <!-- Divider -->
                    <div class="modal-divider">OR SEARCH MANUALLY</div>

                    <!-- (a) Search Input Filter -->
                    <div class="form-group" style="margin-bottom: 0.75rem;">
                        <input type="text" id="locationSearchInput" class="form-control" 
                               placeholder="🔍 Search area or city (e.g. Koramangala)..." autocomplete="off">
                    </div>

                    <!-- (a) Dropdown Selector -->
                    <div class="form-group" style="margin-bottom: 0.75rem;">
                        <label class="form-label" for="locationSelectDropdown" style="font-size: 0.82rem; color: #6b7280;">
                            Choose from dropdown:
                        </label>
                        <select id="locationSelectDropdown" class="form-control">
                            ${locationsToRender.map(loc => `
                                <option value="${loc}" ${loc.toLowerCase() === currentLocation.toLowerCase() ? 'selected' : ''}>
                                    ${loc}
                                </option>
                            `).join('')}
                        </select>
                    </div>

                    <!-- Quick Pick Tags -->
                    <div style="font-size: 0.82rem; font-weight: 600; color: #4b5563; margin-top: 0.5rem;">
                        Bengaluru Theatre Areas & Hubs:
                    </div>
                    <div class="location-tag-list" id="locationTagList">
                        ${locationsToRender.map(loc => `
                            <button type="button" class="location-tag ${loc.toLowerCase() === currentLocation.toLowerCase() ? 'active' : ''}" 
                                    data-location="${loc}">
                                ${loc}
                            </button>
                        `).join('')}
                    </div>

                    <!-- Viva Explanation Hint -->
                    <div style="margin-top: 1.25rem; font-size: 0.78rem; color: #6b7280; background: #f9fafb; padding: 0.6rem; border-radius: var(--radius-sm); border: 1px solid #e5e7eb;">
                        <strong>Viva Note:</strong> Live location computes the Euclidean distance 
                        <code>d = √((lat₁-lat₂)² + (lng₁-lng₂)²)</code> to match your closest theatre area.
                    </div>
                </div>
            </div>
        `;

        document.body.appendChild(modalBackdrop);

        // Bind events inside the modal
        this.bindModalEvents(modalBackdrop);

        // Apply translations inside the location modal (FR11)
        if (window.LanguageModule) {
            window.LanguageModule.applyLanguage();
        }
    },

    /**
     * bindModalEvents()
     * WHAT IT DOES: Attaches click, search, and live location handlers inside the modal.
     */
    bindModalEvents: function(modalElement) {
        // 1. Close button
        const closeBtn = document.getElementById('btnCloseLocationModal');
        if (closeBtn) {
            closeBtn.addEventListener('click', () => this.closeLocationModal());
        }

        // 2. Click outside card to close
        modalElement.addEventListener('click', (e) => {
            if (e.target === modalElement) {
                this.closeLocationModal();
            }
        });

        // 3. Live Geolocation Button (FR3)
        const liveBtn = document.getElementById('btnModalUseLiveGps');
        if (liveBtn) {
            liveBtn.addEventListener('click', () => this.useLiveLocation());
        }

        // 4. Dropdown change
        const dropdown = document.getElementById('locationSelectDropdown');
        if (dropdown) {
            dropdown.addEventListener('change', (e) => {
                this.selectLocation(e.target.value);
            });
        }

        // 5. Quick pick tags click
        const tagList = document.getElementById('locationTagList');
        if (tagList) {
            tagList.addEventListener('click', (e) => {
                const target = e.target.closest('.location-tag');
                if (target) {
                    const loc = target.getAttribute('data-location');
                    this.selectLocation(loc);
                }
            });
        }

        // 6. Text search filter for tags & dropdown
        const searchInput = document.getElementById('locationSearchInput');
        if (searchInput) {
            searchInput.addEventListener('input', (e) => {
                const query = e.target.value.trim().toLowerCase();
                const tags = tagList.querySelectorAll('.location-tag');
                tags.forEach(tag => {
                    const loc = tag.getAttribute('data-location').toLowerCase();
                    if (loc.includes(query)) {
                        tag.style.display = 'inline-block';
                    } else {
                        tag.style.display = 'none';
                    }
                });
            });

            // Enter key selects first visible match
            searchInput.addEventListener('keypress', (e) => {
                if (e.key === 'Enter') {
                    const visibleTag = tagList.querySelector('.location-tag[style*="inline-block"], .location-tag:not([style*="display: none"])');
                    if (visibleTag) {
                        this.selectLocation(visibleTag.getAttribute('data-location'));
                    } else if (searchInput.value.trim()) {
                        this.selectLocation(searchInput.value.trim());
                    }
                }
            });
        }
    },

    /**
     * closeLocationModal()
     * WHAT IT DOES: Removes the location modal from the document.
     */
    closeLocationModal: function() {
        const modal = document.getElementById('locationModalBackdrop');
        if (modal) {
            modal.remove();
        }
    },

    /**
     * useLiveLocation()
     * 
     * WHAT IT DOES:
     * Invokes navigator.geolocation to detect device coordinates, compares them
     * against our 4 Bengaluru theatre areas using the Euclidean distance formula,
     * and sets the closest location.
     * 
     * Handles the case where the user denies permission with a friendly message.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR3 prompt requirement:
     * "For live location, find the nearest of our theatre areas by comparing
     * latitude/longitude with a simple distance formula, and explain the formula in a comment.
     * Handle the case where the user denies location permission with a friendly message."
     */
    useLiveLocation: function() {
        const notice = document.getElementById('locationModalNotice');
        const liveBtn = document.getElementById('btnModalUseLiveGps');

        // Check browser support
        if (!navigator.geolocation) {
            this.showNotice(notice, 'warning', 'Geolocation is not supported by your browser. Please choose an area manually.');
            Common.showToast('Geolocation is not supported by your browser.', 'error');
            return;
        }

        // Show loading state
        if (liveBtn) {
            liveBtn.innerHTML = '<span>⏳</span><span>Acquiring GPS coordinates...</span>';
            liveBtn.disabled = true;
        }
        this.showNotice(notice, 'warning', 'Requesting GPS access from your browser...');

        // Call standard browser Geolocation API
        navigator.geolocation.getCurrentPosition(
            // Success Callback
            (position) => {
                const userLat = position.coords.latitude;
                const userLng = position.coords.longitude;

                // Find nearest theatre area using Euclidean distance formula
                const nearest = this.findNearestTheatreArea(userLat, userLng);

                // Show success notice
                this.showNotice(notice, 'success', `📍 Nearest cinema area: <strong>${nearest.name}</strong> (${nearest.theatre})`);

                setTimeout(() => {
                    this.selectLocation(nearest.name);
                    Common.showToast(`📍 Nearest cinema found: ${nearest.name} (${nearest.theatre})`, 'success');
                }, 800);
            },
            // Error Callback (Handles permission denied gracefully)
            (error) => {
                if (liveBtn) {
                    liveBtn.innerHTML = '<span>📡</span><span>Use my live location (GPS)</span>';
                    liveBtn.disabled = false;
                }

                // Prompt requirement: "Handle the case where the user denies location permission with a friendly message"
                let friendlyMessage;
                if (error.code === error.PERMISSION_DENIED) {
                    friendlyMessage = 'Location access was denied. No problem! Please select your area or city manually from the list below.';
                } else if (error.code === error.TIMEOUT) {
                    friendlyMessage = 'Location request timed out. Please choose your area from the list.';
                } else {
                    friendlyMessage = 'Unable to determine your GPS location. Please choose an area manually.';
                }

                this.showNotice(notice, 'warning', '⚠️ ' + friendlyMessage);
                Common.showToast(friendlyMessage, 'info');
            },
            // Options: 10 second timeout, low power mode
            { timeout: 10000, enableHighAccuracy: false }
        );
    },

    /**
     * findNearestTheatreArea()
     * 
     * WHAT IT DOES:
     * Compares user (lat, lng) to our 4 Bengaluru theatre areas using the Euclidean
     * distance formula and returns the area with the minimum distance.
     * 
     * DISTANCE FORMULA EXPLANATION (FOR VIVA):
     * d = sqrt((userLat - areaLat)^2 + (userLng - areaLng)^2)
     * For locations within an urban city (~30 km), the flat-surface approximation
     * is accurate to within a few meters and runs instantly without complex spherical math.
     * 
     * @param {number} userLat Latitude in decimal degrees
     * @param {number} userLng Longitude in decimal degrees
     * @returns {Object} Nearest theatre area object from this.theatreAreas
     */
    findNearestTheatreArea: function(userLat, userLng) {
        let nearestArea = this.theatreAreas[0];
        let minDistance = Number.MAX_VALUE;

        for (let i = 0; i < this.theatreAreas.length; i++) {
            const area = this.theatreAreas[i];

            // Euclidean distance calculation:
            // d = sqrt((lat1 - lat2)^2 + (lng1 - lng2)^2)
            const dLat = userLat - area.lat;
            const dLng = userLng - area.lng;
            const distance = Math.sqrt((dLat * dLat) + (dLng * dLng));

            if (distance < minDistance) {
                minDistance = distance;
                nearestArea = area;
            }
        }

        return nearestArea;
    },

    /**
     * selectLocation()
     * 
     * WHAT IT DOES:
     * 1. Saves location string in localStorage ('selectedLocation' and 'selectedCity').
     * 2. Updates the header button label.
     * 3. Dispatches 'locationChanged' and 'cityChanged' events for page filtering.
     * 4. Closes the modal and shows a confirmation toast.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR3 requirement: "Save the chosen location in localStorage and show it in the header."
     */
    selectLocation: function(locationName) {
        if (!locationName || !locationName.trim()) return;

        const cleanLoc = locationName.trim();

        // 1. Save in localStorage
        localStorage.setItem('selectedLocation', cleanLoc);
        localStorage.setItem('selectedCity', cleanLoc); // for backward compatibility

        // 2. Update header display
        this.updateHeaderDisplay();

        // 3. Dispatch events to notify other modules (movies.js, shows.js)
        window.dispatchEvent(new CustomEvent('locationChanged', { detail: { location: cleanLoc } }));
        window.dispatchEvent(new CustomEvent('cityChanged', { detail: { city: cleanLoc } }));

        // 4. Close modal
        this.closeLocationModal();

        // 5. Toast feedback
        Common.showToast('📍 Location set to: ' + cleanLoc, 'info');
    },

    /**
     * showNotice()
     * WHAT IT DOES: Displays feedback banner inside the modal.
     */
    showNotice: function(container, type, message) {
        if (!container) return;
        container.className = 'location-notice notice-' + type;
        container.innerHTML = message;
        container.style.display = 'block';
    }
};

// Auto-initialize when DOM is loaded
document.addEventListener('DOMContentLoaded', function() {
    LocationModule.init();
});

// Export to window
window.LocationModule = LocationModule;
