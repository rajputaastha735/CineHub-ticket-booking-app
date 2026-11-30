// ============================================================================
// FR/NFR number(s) implemented here: Shared Helpers (FR1 to FR12), NFR3.2 (Health Polling & Downtime Banner), NFR5.1 (Port 8081 Backup Failover)
// Description: Provides shared backend API fetch helper with backup port failover,
//              30-second health check polling, red downtime warning banner,
//              localStorage user persistence, toast notifications, and shared navigation.
// ============================================================================

/**
 * Common Helpers Module
 * 
 * WHAT IT DOES:
 *  1. apiCall(url, method, data): Centralized fetch wrapper for backend REST APIs.
 *  2. getUser(), setUser(user), clearUser(): localStorage user session manager.
 *  3. showToast(message, type): Visual popup notifications (success, error, info).
 *  4. injectSharedHeaderFooter(): Injects consistent header & footer into every HTML page.
 * 
 * WHY IT IS NEEDED:
 * Avoids code duplication across all 7 HTML pages and satisfies Rule 6 (Consistent Header).
 */
const Common = {

    // ------------------------------------------------------------------------
    // NFR5.1: High Availability Standby Failover (Primary 8080 <-> Backup 8081)
    // ------------------------------------------------------------------------
    primaryPort: 8080,
    backupPort: 8081,
    activeHost: '', // Empty means default origin (usually port 8080); switches to 'http://localhost:8081' on failover

    /**
     * resolveEndpointUrl()
     * WHAT IT DOES: Prepends backup server host (http://localhost:8081) when failover is active.
     * WHY IT IS NEEDED: Fulfills NFR5.1 backup port failover.
     */
    resolveEndpointUrl: function(url, forceBackup) {
        if (!url) return '';
        if (url.startsWith('http://') || url.startsWith('https://')) {
            return url;
        }
        const cleanPath = url.startsWith('/') ? url : '/' + url;
        if (forceBackup || this.activeHost === 'http://localhost:8081') {
            return 'http://localhost:8081' + cleanPath;
        }
        return cleanPath;
    },

    // ------------------------------------------------------------------------
    // NFR4: Consistent Loading Spinner & Empty State Components
    // ------------------------------------------------------------------------
    /**
     * renderSpinner()
     * Generates a consistent dark-red cinema loading spinner (NFR4).
     */
    renderSpinner: function(text) {
        text = text || 'Loading...';
        return `
            <div class="spinner-container" role="status" aria-live="polite">
                <div class="cinema-spinner" aria-hidden="true"></div>
                <p style="margin: 0; font-size: 0.95rem; font-weight: 600;">${text}</p>
            </div>
        `;
    },

    /**
     * renderEmptyState()
     * Generates an accessible, responsive empty state card (NFR4).
     */
    renderEmptyState: function(icon, title, desc, actionHtml) {
        return `
            <div class="empty-state" role="region" aria-label="${title}">
                <div class="empty-state-icon" aria-hidden="true">${icon || '🎬'}</div>
                <h3 class="empty-state-title">${title}</h3>
                <p class="empty-state-desc">${desc || ''}</p>
                ${actionHtml ? `<div class="empty-state-action">${actionHtml}</div>` : ''}
            </div>
        `;
    },

    // ------------------------------------------------------------------------
    // 1. Backend API Call Helper (With NFR5.1 Automatic Backup Server Failover)
    // ------------------------------------------------------------------------
    /**
     * apiCall()
     * WHAT IT DOES: Makes HTTP requests using window.fetch() and returns a Promise with parsed JSON.
     *               If the primary server (port 8080) fails with a network connection error,
     *               it automatically falls back and retries on backup server (port 8081).
     * WHY IT IS NEEDED: Standardizes error handling and satisfies NFR5.1 High Availability.
     */
    apiCall: function(url, method, data) {
        const self = this;
        method = method ? method.toUpperCase() : 'GET';
        const options = {
            method: method,
            headers: {}
        };

        // Attach active session token (NFR1: Session Authentication)
        const token = this.getToken();
        if (token) {
            options.headers['Authorization'] = 'Bearer ' + token;
            options.headers['X-Session-Token'] = token;
        }

        if (data && (method === 'POST' || method === 'PUT')) {
            options.headers['Content-Type'] = 'application/json';
            options.body = JSON.stringify(data);
        }

        const primaryTarget = self.resolveEndpointUrl(url, false);

        return fetch(primaryTarget, options)
            .then(function(response) {
                return response.json().then(function(json) {
                    if (!response.ok) {
                        return Promise.reject(json.message || 'API request failed with status ' + response.status);
                    }
                    return json;
                });
            })
            .catch(function(err) {
                // NFR5.1 Failover: If port 8080 connection fails, retry on backup server port 8081!
                const isNetworkError = (err instanceof TypeError || String(err).includes('Failed to fetch') || String(err).includes('NetworkError'));
                if (isNetworkError && self.activeHost !== 'http://localhost:8081') {
                    const backupTarget = self.resolveEndpointUrl(url, true);
                    console.warn(`[NFR5.1 Failover] Primary server (8080) unreachable. Attempting backup server: ${backupTarget}`);

                    return fetch(backupTarget, options)
                        .then(function(backupResponse) {
                            // Backup responded! Permanently switch activeHost to backup port 8081
                            self.activeHost = 'http://localhost:8081';
                            console.log(">>> [NFR5.1 Failover] Successfully switched active host to backup server on port 8081!");
                            return backupResponse.json().then(function(json) {
                                if (!backupResponse.ok) {
                                    return Promise.reject(json.message || 'Backup API request failed with status ' + backupResponse.status);
                                }
                                return json;
                            });
                        });
                }
                return Promise.reject(err);
            });
    },

    // ------------------------------------------------------------------------
    // 2. User Session Helper (localStorage)
    // ------------------------------------------------------------------------
    /**
     * getUser()
     * WHAT IT DOES: Reads currently logged-in user from localStorage.
     * WHY IT IS NEEDED: Used across booking, payment, and tickets pages to verify login.
     */
    getUser: function() {
        const stored = localStorage.getItem('cinemaCustomer');
        if (stored) {
            try {
                return JSON.parse(stored);
            } catch (e) {
                return null;
            }
        }
        return null;
    },

    /**
     * getToken()
     * WHAT IT DOES: Reads active session UUID token from localStorage.
     * WHY IT IS NEEDED: Fulfills FR2 session tracking.
     */
    getToken: function() {
        return localStorage.getItem('sessionToken');
    },

    /**
     * setUser()
     * WHAT IT DOES: Stores user profile and optional UUID session token in localStorage.
     * WHY IT IS NEEDED: Fulfills FR2: "Save token and user in localStorage".
     */
    setUser: function(user, token) {
        if (user) {
            localStorage.setItem('cinemaCustomer', JSON.stringify(user));
        }
        if (token) {
            localStorage.setItem('sessionToken', token);
        }
        this.updateHeaderAuthView();
    },

    /**
     * clearUser()
     * WHAT IT DOES: Notifies backend /api/auth/logout and removes user & token from localStorage.
     * WHY IT IS NEEDED: Invalidates session both on server and in browser.
     */
    clearUser: function() {
        const token = this.getToken();
        if (token) {
            // Call backend logout asynchronously to clear in-memory HashMap in AuthService
            fetch('/api/auth/logout', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ token: token })
            }).catch(function() {
                // Ignore network errors during logout
            });
        }
        localStorage.removeItem('cinemaCustomer');
        localStorage.removeItem('sessionToken');
        this.updateHeaderAuthView();
    },

    /**
     * requireAuth()
     * WHAT IT DOES: Checks if the user is authenticated. If not, blocks access and redirects to login.html.
     * WHY IT IS NEEDED: Fulfills FR2 prompt requirement: "block booking pages when not logged in (redirect to login.html)".
     * 
     * @param {string} customMessage Optional notification message to show the user
     * @returns {boolean} true if authenticated, false if redirected
     */
    requireAuth: function(customMessage) {
        const user = this.getUser();
        if (!user) {
            const msg = customMessage || 'Please sign in to proceed with your booking.';
            this.showToast(msg, 'error');

            // Construct current page redirect URL with query params
            const currentPage = window.location.pathname.substring(window.location.pathname.lastIndexOf('/') + 1);
            const redirectUrl = currentPage + window.location.search;

            setTimeout(function() {
                window.location.href = 'login.html?redirect=' + encodeURIComponent(redirectUrl);
            }, 600);
            return false;
        }
        return true;
    },

    // ------------------------------------------------------------------------
    // 3. Toast Message System
    // ------------------------------------------------------------------------
    /**
     * showToast()
     * WHAT IT DOES: Displays an animated popup message in the bottom right corner.
     * WHY IT IS NEEDED: Clean, non-intrusive feedback for actions like login, booking, or errors.
     */
    showToast: function(message, type) {
        type = type || 'info'; // 'success', 'error', 'info'

        let container = document.getElementById('toast-container');
        if (!container) {
            container = document.createElement('div');
            container.id = 'toast-container';
            container.className = 'toast-container';
            document.body.appendChild(container);
        }

        const toast = document.createElement('div');
        toast.className = 'toast toast-' + type;

        let icon = 'ℹ️';
        if (type === 'success') icon = '✅';
        if (type === 'error') icon = '⚠️';

        toast.innerHTML = '<span>' + icon + '</span><span>' + message + '</span>';
        container.appendChild(toast);

        // Auto dismiss after 3.5 seconds
        setTimeout(function() {
            toast.style.opacity = '0';
            setTimeout(function() {
                if (toast.parentNode) {
                    toast.parentNode.removeChild(toast);
                }
            }, 300);
        }, 3500);
    },

    // ------------------------------------------------------------------------
    // 4. Shared Header & Footer Dynamic Injection
    // ------------------------------------------------------------------------
    /**
     * injectSharedHeaderFooter()
     * WHAT IT DOES: Builds the consistent header and footer HTML and inserts them into placeholders.
     * WHY IT IS NEEDED: Implements shared navigation across all HTML pages via vanilla JS.
     */
    injectSharedHeaderFooter: function() {
        // Shared Header HTML
        const headerHTML = `
        <!-- NFR3.2: 24/7 Availability Technical Issues / Downtime Alert Banner -->
        <div id="healthWarningBanner" class="health-warning-banner" style="display: none; background: #dc2626; color: #ffffff; text-align: center; padding: 0.85rem 1rem; font-weight: 700; font-size: 0.95rem; box-shadow: 0 4px 12px rgba(220, 38, 38, 0.4); position: sticky; top: 0; z-index: 99999;">
            ⚠️ We're facing technical issues. Please try again shortly.
        </div>

        <header class="main-header">
            <div class="nav-container">
                <a href="index.html" class="logo">
                    🎬 Cinema<span>Hub</span>
                </a>

                <nav class="nav-links">
                    <a href="index.html" class="nav-link" id="nav-movies" data-i18n="nav_movies">Movies</a>
                    <a href="tickets.html" class="nav-link" id="nav-tickets" data-i18n="nav_bookings">My Bookings</a>
                </nav>

                <div class="nav-controls">
                    <!-- Location Selection Button (FR3: Manual Search & Live GPS Modal) -->
                    <button id="btnHeaderLocationModal" class="btn-header-loc" title="Select Cinema Area or Live GPS (FR3)" aria-label="Select Cinema Location">
                        <span>📍</span>
                        <span id="headerCurrentLocationLabel">Koramangala</span>
                        <span style="font-size: 0.7rem; opacity: 0.85;">▼</span>
                    </button>

                    <!-- Preferred Language Dropdown (FR11: English, Hindi, Kannada) -->
                    <select id="headerLangSelect" class="header-select language-picker" title="Select Preferred Language (FR11)" aria-label="Select Preferred Language">
                        <option value="en">🌐 English</option>
                        <option value="hi">🌐 हिंदी (Hindi)</option>
                        <option value="kn">🌐 ಕನ್ನಡ (Kannada)</option>
                    </select>

                    <!-- Search Bar (FR4) -->
                    <div class="search-box">
                        <span class="search-icon" aria-hidden="true">🔍</span>
                        <input type="text" id="headerSearchInput" placeholder="Search movies..." aria-label="Search movies by title or genre" data-i18n-placeholder="search_placeholder">
                    </div>
                </div>

                <div class="nav-auth" id="headerAuthContainer">
                    <!-- Injected dynamically by updateHeaderAuthView() -->
                </div>
            </div>
        </header>
        `;

        // Shared Footer HTML
        const footerHTML = `
        <footer class="main-footer">
            <div class="footer-content">
                <div class="footer-section">
                    <h4>🎬 CinemaHub Online Booking</h4>
                    <p>College Project: Fundamentals of SDLC (CSC203B). Built with Java 17, Spring Boot, H2 Database, and vanilla HTML/CSS/JS without external libraries.</p>
                </div>
                <div class="footer-section">
                    <h4>Quick Links</h4>
                    <p>
                        • <a href="index.html" style="color: #ffcccc; text-decoration: none;">Browse Movies</a><br>
                        • <a href="tickets.html" style="color: #ffcccc; text-decoration: none;">Ticket Cancellation & Policy</a><br>
                        • <a href="admin.html" style="color: #ffcccc; text-decoration: none;">Admin Portal (UML Admin Actor)</a><br>
                        • <a href="/h2-console" target="_blank" style="color: #ffcccc; text-decoration: none;">H2 Database Console</a>
                    </p>
                </div>
            </div>
            <div class="footer-bottom">
                &copy; 2026 Online Movie Ticket Booking System. Clean MVC Architecture.
            </div>
        </footer>
        `;

        // Insert into placeholders
        const headerPlaceholder = document.getElementById('header-placeholder');
        if (headerPlaceholder) {
            headerPlaceholder.innerHTML = headerHTML;
        }

        const footerPlaceholder = document.getElementById('footer-placeholder');
        if (footerPlaceholder) {
            footerPlaceholder.innerHTML = footerHTML;
        }

        // Setup Header Behaviors
        this.setupHeaderBehaviors();
        this.updateHeaderAuthView();
        this.startHealthPolling(); // NFR3.2: Start 30s health check polling

        // Ensure Favicon is attached (NFR4)
        if (!document.querySelector('link[rel="icon"]')) {
            const fav = document.createElement('link');
            fav.rel = 'icon';
            fav.type = 'image/svg+xml';
            fav.href = 'favicon.svg';
            document.head.appendChild(fav);
        }

        // Ensure LocationModule script is available on every page for FR3
        if (!window.LocationModule && !document.querySelector('script[src*="location.js"]')) {
            const locScript = document.createElement('script');
            locScript.src = 'js/location.js';
            document.body.appendChild(locScript);
        }

        // Ensure LanguageModule script is available on every page for FR11
        if (!window.LanguageModule && !document.querySelector('script[src*="language.js"]')) {
            const langScript = document.createElement('script');
            langScript.src = 'js/language.js';
            langScript.onload = function() {
                if (window.LanguageModule) window.LanguageModule.applyLanguage();
            };
            document.body.appendChild(langScript);
        } else if (window.LanguageModule) {
            window.LanguageModule.applyLanguage();
        }
    },

    /**
     * setupHeaderBehaviors()
     * WHAT IT DOES: Connects header location modal trigger, language dropdown, and search input.
     * WHY IT IS NEEDED: Makes navigation interactive on every page (FR3, FR4, FR11).
     */
    setupHeaderBehaviors: function() {
        const locBtn = document.getElementById('btnHeaderLocationModal');
        const locLabel = document.getElementById('headerCurrentLocationLabel');
        const langSelect = document.getElementById('headerLangSelect');
        const searchInput = document.getElementById('headerSearchInput');

        // Restore location preference from localStorage (FR3)
        const savedLocation = localStorage.getItem('selectedLocation') || 
                              localStorage.getItem('selectedCity') || 
                              'Koramangala';
        if (locLabel) {
            locLabel.textContent = savedLocation;
        }

        // Open Location Modal on clicking header location button (FR3)
        if (locBtn) {
            locBtn.addEventListener('click', function() {
                if (window.LocationModule) {
                    window.LocationModule.openLocationModal();
                } else {
                    console.warn("LocationModule not loaded yet. Attempting dynamically...");
                }
            });
        }

        // Keep header location text updated when user changes location
        window.addEventListener('locationChanged', function(e) {
            if (locLabel && e.detail && e.detail.location) {
                locLabel.textContent = e.detail.location;
            }
        });

        // Restore and bind language preference (FR11)
        if (langSelect) {
            const currentLang = window.LanguageModule ? window.LanguageModule.getCurrentLanguage() : (localStorage.getItem('preferred_language') || 'en');
            langSelect.value = currentLang;
            langSelect.addEventListener('change', function(e) {
                const chosen = e.target.value;
                if (window.applyLanguage) {
                    window.applyLanguage(chosen);
                } else if (window.LanguageModule) {
                    window.LanguageModule.setLanguage(chosen);
                } else {
                    localStorage.setItem('preferred_language', chosen);
                }
            });
        }

        // Search Bar Event (FR4)
        if (searchInput) {
            searchInput.addEventListener('keypress', function(e) {
                if (e.key === 'Enter') {
                    const query = searchInput.value.trim();
                    if (!window.location.pathname.includes('index.html')) {
                        window.location.href = 'index.html?search=' + encodeURIComponent(query);
                    } else if (window.MoviesModule) {
                        window.MoviesModule.currentSearch = query;
                        window.MoviesModule.searchMovies(query);
                    }
                }
            });
        }
    },

    /**
     * updateHeaderAuthView()
     * WHAT IT DOES: Switches between Sign In link and User Badge + Logout button.
     * WHY IT IS NEEDED: Consistent login status display on all pages.
     */
    updateHeaderAuthView: function() {
        const container = document.getElementById('headerAuthContainer');
        if (!container) return;

        const user = this.getUser();
        if (user) {
            // Prompt requirement (FR2): show "Hi, <name>" and a Logout button in the header
            container.innerHTML = `
                <div class="user-tag" style="display: flex; align-items: center; gap: 0.65rem;">
                    <span style="font-weight: 700; color: #ffffff;"><span data-i18n="hi_user">Hi</span>, ${user.name}</span>
                    <button id="btnHeaderLogout" class="btn-logout-header" title="Sign out of CinemaHub" data-i18n="nav_logout">Logout</button>
                </div>
            `;
            const logoutBtn = document.getElementById('btnHeaderLogout');
            if (logoutBtn) {
                logoutBtn.addEventListener('click', function() {
                    Common.clearUser();
                    Common.showToast('Logged out successfully', 'info');
                    setTimeout(function() {
                        window.location.href = 'login.html';
                    }, 500);
                });
            }
        } else {
            container.innerHTML = `
                <a href="login.html" class="btn-auth" data-i18n="nav_login">Sign In</a>
            `;
        }
        if (window.LanguageModule) {
            window.LanguageModule.applyLanguage();
        }
    },

    // ------------------------------------------------------------------------
    // NFR3.2: 24/7 Availability Health Check Polling & Downtime Alert
    // ------------------------------------------------------------------------
    /**
     * startHealthPolling()
     * WHAT IT DOES: Polls GET /api/health every 30 seconds.
     *               If status is "DOWN" or the endpoint is unreachable, reveals a red banner:
     *               "We're facing technical issues. Please try again shortly."
     *               If status returns to "UP", hides the banner.
     * WHY IT IS NEEDED: Fulfills NFR3.2 continuous availability monitoring.
     */
    startHealthPolling: function() {
        const self = this;
        const bannerId = 'healthWarningBanner';

        const checkHealth = function() {
            const banner = document.getElementById(bannerId);
            const targetUrl = self.resolveEndpointUrl('/api/health');

            fetch(targetUrl)
                .then(function(response) {
                    return response.json().then(function(data) {
                        return { ok: response.ok, data: data };
                    });
                })
                .then(function(res) {
                    if (res.data && res.data.status === 'UP') {
                        // System healthy: hide banner
                        if (banner) {
                            banner.style.display = 'none';
                        }
                    } else {
                        // Status is DOWN (e.g. maintenance downtime or db failure)
                        if (banner) {
                            banner.style.display = 'block';
                        }
                    }
                })
                .catch(function(err) {
                    // Endpoint unreachable / connection refused
                    // Attempt failover check to backup port 8081 if applicable (NFR5.1)
                    if (self.activeHost !== 'http://localhost:8081') {
                        fetch('http://localhost:8081/api/health')
                            .then(function(backupResp) {
                                return backupResp.json();
                            })
                            .then(function(backupData) {
                                if (backupData && backupData.status === 'UP') {
                                    self.activeHost = 'http://localhost:8081';
                                    console.log(">>> [NFR5.1 Failover] Health restored via backup server on port 8081.");
                                    if (banner) banner.style.display = 'none';
                                    return;
                                }
                                if (banner) banner.style.display = 'block';
                            })
                            .catch(function() {
                                if (banner) banner.style.display = 'block';
                            });
                    } else {
                        if (banner) banner.style.display = 'block';
                    }
                });
        };

        // Run initial health check immediately on page load
        checkHealth();

        // NFR3.2 Requirement: Poll every 30 seconds
        setInterval(checkHealth, 30000);
    }
};

// Automatically inject shared header and footer when DOM is ready
document.addEventListener('DOMContentLoaded', function() {
    Common.injectSharedHeaderFooter();
});

// Export to global scope
window.Common = Common;
