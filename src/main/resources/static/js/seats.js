// ============================================================================
// FR number(s) implemented here: FR5 (Seat Selection & Number of Seats), NFR2 (Loading Skeleton & 30s SLA Monitor), Concessions
// Description: SeatsModule managing "How many seats?" selection (1-10),
//              visual auditorium seat grid (rows A-J), loading skeleton,
//              30-second SLA performance monitoring, live price calculation,
//              legend display, double-booking concurrency prevention check,
//              and cinema refreshments add-on (popcorn, nachos, cold drinks).
// ============================================================================

/*
 * ============================================================================
 * HOW FR5 & DOUBLE-BOOKING PREVENTION WORK (VIVA EXPLANATION):
 * ----------------------------------------------------------------------------
 * 1. HOW MANY SEATS SELECTION (FR5):
 *    - Before picking individual seats on the map, the user selects the number
 *      of tickets they want to book (numbers 1 to 10).
 *    - The chosen quota is stored in SeatsModule.seatQuota (defaults to 2 seats).
 *    - The UI limits the user's interactive selections to exactly this quota.
 *    - If the user attempts to click an additional seat after reaching their quota,
 *      a friendly notification prompts them to either deselect an existing seat
 *      or adjust their seat count.
 * 
 * 2. AUDITORIUM SEAT GRID (ROWS A-J, COLUMNS 1-10):
 *    - The seat layout is fetched from GET /api/shows/{id}/seats.
 *    - Every seat belongs to one of three visual states:
 *      (a) AVAILABLE (white with subtle border) - Clickable to select.
 *      (b) SELECTED  (velvet red) - Currently chosen by the customer.
 *      (c) BOOKED    (grey disabled) - Read from Booking.seatNumbers in database;
 *                    cannot be clicked.
 * 
 * 3. LIVE TOTAL PRICE CALCULATION:
 *    - Each seat has a price (e.g. Rs. 220 for 2D, Rs. 320 for 3D) obtained
 *      dynamically from Show.pricePerSeat.
 *    - Live Total = seatCount * ticketPrice.
 *    - Dynamically updates as seats are clicked or count is changed.
 * 
 * 4. DOUBLE-BOOKING CONCURRENCY PREVENTION (POST /api/bookings/hold):
 *    - When the user clicks "Proceed to Payment", the frontend sends the selected
 *      seat codes to the backend endpoint POST /api/bookings/hold.
 *    - The backend re-queries all confirmed bookings right at that instant.
 *    - If another customer completed booking for any of these seats in the meantime,
 *      the server returns HTTP 409 Conflict.
 *    - The frontend catches this error, notifies the user with a toast, and
 *      refreshes the seat map so the colliding seat appears grey/booked.
 * ============================================================================
 */

/**
 * SeatsModule
 * 
 * WHAT IT DOES:
 * Encapsulates all client-side logic for cinema seat selection, quota enforcement,
 * visual auditorium rendering, pricing calculations, and pre-checkout seat hold.
 * 
 * WHY IT IS NEEDED:
 * Fulfills Functional Requirement FR5.
 */
const SeatsModule = {

    // ========================================================================
    // NFR2 SLA SPECIFICATION:
    // Seat map must load within 30 seconds after selection / payment.
    // ========================================================================
    SEAT_MAP_MAX_SECONDS: 30,

    currentShowId: null,      // Primary key of selected show
    ticketPrice: 0,           // Price per seat (Rs.)
    seatQuota: 2,             // Chosen number of seats to book (1-10, default 2)
    selectedSeats: [],        // Array of selected seat codes (e.g., ['A1', 'A2'])
    showMetadata: {},         // Metadata (movie name, theatre name, timing, format)

    // Concessions / Refreshments (Product + RefreshmentCart in UML diagram)
    refreshments: [],         // Array of products from /api/refreshments
    cartQuantities: {},       // Map of { productId: quantity }
    refreshmentTotal: 0,      // Total in Rs. for refreshments

    /**
     * initSeatCountPicker()
     * 
     * WHAT IT DOES:
     * Generates buttons numbered 1 through 10 in the "How many seats?" container.
     * Highlights the current active quota and binds click handlers.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR5 requirement: "first ask 'How many seats?' (1-10)".
     * 
     * @param {string} containerId ID of container element (e.g. 'seatCountButtons')
     */
    initSeatCountPicker: function(containerId) {
        const container = document.getElementById(containerId || 'seatCountButtons');
        if (!container) return;

        let html = '';
        for (let i = 1; i <= 10; i++) {
            const isActive = (i === this.seatQuota) ? 'active' : '';
            html += `
                <button type="button" 
                        class="seat-count-btn ${isActive}" 
                        data-count="${i}" 
                        onclick="SeatsModule.setSeatQuota(${i})">
                    ${i}
                </button>
            `;
        }
        container.innerHTML = html;
        this.updateQuotaBadge();
    },

    /**
     * setSeatQuota()
     * 
     * WHAT IT DOES:
     * Updates the chosen number of seats (1-10).
     * If the user already selected more seats than the new quota, trims excess seats
     * and updates their visual styling back to available.
     * 
     * WHY IT IS NEEDED:
     * Allows users to change their ticket count at any time before proceeding.
     * 
     * @param {number} count Chosen number of seats (1-10)
     */
    setSeatQuota: function(count) {
        this.seatQuota = parseInt(count, 10);

        // Highlight active count button
        const buttons = document.querySelectorAll('.seat-count-btn');
        buttons.forEach(function(btn) {
            const btnCount = parseInt(btn.getAttribute('data-count'), 10);
            if (btnCount === count) {
                btn.classList.add('active');
            } else {
                btn.classList.remove('active');
            }
        });

        // Update quota badge text
        this.updateQuotaBadge();

        // If currently selected seats exceed the new quota, trim excess seats
        if (this.selectedSeats.length > this.seatQuota) {
            const excessSeats = this.selectedSeats.slice(this.seatQuota);
            this.selectedSeats = this.selectedSeats.slice(0, this.seatQuota);

            // Revert styling of unselected excess seats
            excessSeats.forEach(function(code) {
                const seatEl = document.querySelector(`.seat[data-seat-code="${code}"]`);
                if (seatEl) {
                    seatEl.classList.remove('selected');
                    seatEl.classList.add('available');
                }
            });
        }

        // Refresh live pricing and checkout button state
        this.updateSummary();
    },

    /**
     * updateQuotaBadge()
     * 
     * WHAT IT DOES:
     * Updates the pill badge indicating how many seats are being booked.
     */
    updateQuotaBadge: function() {
        const badge = document.getElementById('seatQuotaBadge');
        if (badge) {
            badge.textContent = `Booking: ${this.seatQuota} Seat${this.seatQuota > 1 ? 's' : ''}`;
        }
    },

    /**
     * renderSkeleton()
     * 
     * WHAT IT DOES:
     * Generates an animated placeholder shimmer skeleton representing the screen
     * and auditorium seat grid (rows A-H, columns 1-10) while data is loading.
     * 
     * WHY IT IS NEEDED:
     * Fulfills NFR2 requirement:
     * "On the frontend show a loading skeleton and a 'taking longer than usual' message if it exceeds 30 s."
     * 
     * @param {HTMLElement} container DOM element where skeleton is inserted
     */
    renderSkeleton: function(container) {
        if (!container) return;
        let html = `
            <div class="seat-skeleton-container" id="seatLoadingSkeleton">
                <div class="seat-skeleton-screen" title="Screen loading..."></div>
        `;
        const skeletonRows = ['A', 'B', 'C', 'D', 'E', 'F', 'G', 'H'];
        for (let i = 0; i < skeletonRows.length; i++) {
            html += `<div class="seat-skeleton-row"><div class="seat-skeleton-label"></div>`;
            for (let j = 0; j < 10; j++) {
                html += `<div class="seat-skeleton-box"></div>`;
            }
            html += `</div>`;
        }
        html += `
                <p style="color: #6b7280; font-size: 0.88rem; margin-top: 1rem; text-align: center;">
                    Loading auditorium layout & checking live seat reservations...
                </p>
            </div>
        `;
        container.innerHTML = html;
    },

    /**
     * loadSeatMap()
     * 
     * WHAT IT DOES:
     * Calls the backend endpoint GET /api/shows/{id}/seats to fetch the complete
     * seat grid (rows A-J, columns 1-10) and flags which seats are already booked.
     * 
     * NFR2 PERFORMANCE & SLA MONITOR:
     * 1. Immediately renders a responsive loading skeleton placeholder.
     * 2. Sets a 30-second timer: if loading exceeds 30s, reveals a warning banner
     *    (#seatMapSlaWarning: "Loading is taking longer than usual (> 30 seconds)...").
     * 3. Clears timer upon fetch completion and logs SLA compliance metrics.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR5 requirement and NFR2 SLA requirement.
     * 
     * @param {number|string} showId Primary key of the selected show
     * @param {string} containerId ID of container element to render seat grid
     */
    loadSeatMap: function(showId, containerId) {
        this.currentShowId = showId;
        this.selectedSeats = [];
        this.updateSummary();

        const container = document.getElementById(containerId || 'seatMapContainer');
        if (!container) return;

        // NFR2: Immediately show the loading skeleton
        this.renderSkeleton(container);

        // NFR2: Reset and hide 30s SLA warning initially
        const slaWarning = document.getElementById('seatMapSlaWarning');
        if (slaWarning) {
            slaWarning.classList.remove('show');
            slaWarning.style.display = 'none';
        }

        // NFR2: Start 30-second SLA timer to show warning if request takes longer than 30 seconds
        const slaTimer = setTimeout(function() {
            if (slaWarning) {
                slaWarning.classList.add('show');
                slaWarning.style.display = 'flex';
                console.warn(`[NFR2 SLA Warning] Seat map load for show ${showId} exceeded ${SeatsModule.SEAT_MAP_MAX_SECONDS} seconds.`);
            }
        }, SeatsModule.SEAT_MAP_MAX_SECONDS * 1000);

        // Initialize "How many seats?" buttons if not already initialized
        this.initSeatCountPicker('seatCountButtons');

        const startTime = Date.now();

        // Call backend API (GET /api/shows/{id}/seats)
        Common.apiCall('/api/shows/' + showId + '/seats')
            .then(function(data) {
                // Clear the 30s SLA warning timer
                clearTimeout(slaTimer);
                if (slaWarning) {
                    slaWarning.classList.remove('show');
                    slaWarning.style.display = 'none';
                }

                const clientElapsedMs = Date.now() - startTime;
                console.log(`[NFR2 SLA Monitor] Seat map loaded in ${clientElapsedMs} ms ` +
                    `(Server execution time: ${data.loadTimeMs || 0} ms, SLA max: ${SeatsModule.SEAT_MAP_MAX_SECONDS}s, Compliant: ${data.slaCompliant !== false})`);

                // Store metadata & ticket price
                SeatsModule.ticketPrice = data.ticketPrice || 220;
                SeatsModule.showMetadata = {
                    movieName: data.movieName || '',
                    theatreName: data.theatreName || '',
                    theatreLocation: data.theatreLocation || '',
                    showTime: data.showTime || '',
                    showDate: data.showDate || '',
                    format: data.format || '2D'
                };

                // Update screening info badge if present
                const showBadge = document.getElementById('selectedShowBadge');
                const badgeText = document.getElementById('badgeShowTime');
                if (showBadge && badgeText) {
                    badgeText.textContent = `${data.theatreName} (${data.theatreLocation}) • ${data.showTime} • ${data.format}`;
                    showBadge.style.display = 'inline-block';
                }

                // Render the interactive seat grid
                SeatsModule.renderSeatMatrix(data, container);
            })
            .catch(function(err) {
                clearTimeout(slaTimer);
                if (slaWarning) {
                    slaWarning.classList.remove('show');
                    slaWarning.style.display = 'none';
                }
                console.error("Error loading seat layout:", err);
                container.innerHTML = '<p style="color: red; text-align: center; padding: 2rem;">Could not load auditorium seats from server.</p>';
            });
    },

    /**
     * renderSeatMatrix()
     * 
     * WHAT IT DOES:
     * Builds and injects HTML for:
     *  1. Curved Cinema Screen indicator ("AUDITORIUM SCREEN THIS WAY")
     *  2. Legend (Available, Selected, Booked)
     *  3. Rows A through J with numbered columns 1 through 10
     * Binds click listeners to available seats.
     * 
     * WHY IT IS NEEDED:
     * Visual auditorium presentation for FR5.
     * 
     * @param {Object} data JSON returned by GET /api/shows/{id}/seats
     * @param {HTMLElement} container DOM element where grid is rendered
     */
    renderSeatMatrix: function(data, container) {
        let html = `
            <!-- Auditorium Screen (Curved display) -->
            <div class="screen-display">
                <div class="screen-label" data-i18n="screen_this_way">AUDITORIUM SCREEN THIS WAY</div>
            </div>

            <!-- Seat Legend (Available, Selected, Booked) -->
            <div class="seat-legend">
                <div class="legend-item">
                    <span class="legend-box available"></span>
                    <span data-i18n="legend_available">Available</span>
                </div>
                <div class="legend-item">
                    <span class="legend-box selected"></span>
                    <span data-i18n="legend_selected">Selected</span>
                </div>
                <div class="legend-item">
                    <span class="legend-box booked"></span>
                    <span data-i18n="legend_booked">Booked (Sold Out)</span>
                </div>
            </div>

            <!-- Seat Matrix Grid (Rows A-J) -->
            <div class="seat-matrix">
        `;

        // Group seats by row letter (e.g. Row 'A', Row 'B')
        const rowMap = {};
        for (let i = 0; i < data.seats.length; i++) {
            const seat = data.seats[i];
            if (!rowMap[seat.row]) {
                rowMap[seat.row] = [];
            }
            rowMap[seat.row].push(seat);
        }

        // Loop through each row in alphabetical order
        for (let r in rowMap) {
            html += `<div class="seat-row"><span class="row-label">${r}</span>`;
            const rowSeats = rowMap[r];

            for (let j = 0; j < rowSeats.length; j++) {
                const s = rowSeats[j];
                const isBooked = (s.isBooked === true || s.isOccupied === true);

                if (isBooked) {
                    // Booked / Occupied seat: disabled, grey, non-clickable
                    html += `
                        <div class="seat booked" 
                             title="Seat ${s.seatCode} (Already Booked)">
                            ${s.number}
                        </div>
                    `;
                } else {
                    // Available seat: clickable
                    const isSelected = SeatsModule.selectedSeats.indexOf(s.seatCode) > -1;
                    const seatClass = isSelected ? 'selected' : 'available';

                    html += `
                        <div class="seat ${seatClass}" 
                             data-seat-code="${s.seatCode}" 
                             title="${s.seatCode} - Rs. ${s.price}">
                            ${s.number}
                        </div>
                    `;
                }
            }
            html += `</div>`;
        }

        html += `</div>`;
        container.innerHTML = html;

        // Attach click listeners to all available seats
        const availableSeats = container.querySelectorAll('.seat.available');
        availableSeats.forEach(function(el) {
            el.addEventListener('click', function() {
                const code = el.getAttribute('data-seat-code');
                SeatsModule.toggleSeat(code, el);
            });
        });

        // Update live price and summary bar
        this.updateSummary();

        // Apply translations to seat legend & controls (FR11)
        if (window.LanguageModule) {
            window.LanguageModule.applyLanguage();
        }
    },

    /**
     * toggleSeat()
     * 
     * WHAT IT DOES:
     * Toggles a seat between selected and available states.
     * Enforces the seat quota limit: if the user tries to select more than their
     * chosen number of seats, displays a helpful notification.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR5 requirement: "Limit selection to the chosen number".
     * 
     * @param {string} seatCode Seat identifier (e.g., "A5", "B2")
     * @param {HTMLElement} element DOM element representing the seat
     */
    toggleSeat: function(seatCode, element) {
        const index = this.selectedSeats.indexOf(seatCode);

        if (index > -1) {
            // Case 1: Seat is already selected -> Deselect it
            this.selectedSeats.splice(index, 1);
            element.classList.remove('selected');
            element.classList.add('available');
        } else {
            // Case 2: Seat is not selected -> Check quota limit
            if (this.selectedSeats.length >= this.seatQuota) {
                // Quota reached: block addition and notify user
                Common.showToast(
                    `You have chosen to book ${this.seatQuota} seat(s). Please deselect a seat or increase seat count above.`,
                    'info'
                );
                return;
            }

            // Quota not reached: select seat
            this.selectedSeats.push(seatCode);
            element.classList.remove('available');
            element.classList.add('selected');
        }

        // Recalculate live total price and update button state
        this.updateSummary();
    },

    /**
     * loadRefreshments()
     * 
     * WHAT IT DOES:
     * Fetches all concession products from GET /api/refreshments and renders
     * an interactive snack card grid with item image, name, price, and [-] [qty] [+] steppers.
     * 
     * WHY IT IS NEEDED:
     * Fulfills prompt requirement:
     * "RefreshmentCart + Product: on the seat page, an 'Add Refreshments' panel
     * (popcorn, coke, nachos...) with quantities, whose total is added to the payment amount
     * (matches the 'Add refreshment' activity in my activity diagram)."
     */
    loadRefreshments: function(containerId) {
        const container = document.getElementById(containerId || 'refreshmentGrid');
        if (!container) return;

        Common.apiCall('/api/refreshments')
            .then(function(products) {
                SeatsModule.refreshments = products || [];
                SeatsModule.renderRefreshments(container);
            })
            .catch(function(err) {
                console.error("Failed to load refreshments:", err);
                if (container) {
                    container.innerHTML = '<p style="color: #6b7280; font-size: 0.85rem;">Could not load refreshments at this time.</p>';
                }
            });
    },

    /**
     * renderRefreshments()
     * Renders products with quantity steppers.
     */
    renderRefreshments: function(container) {
        if (!this.refreshments || this.refreshments.length === 0) {
            container.innerHTML = '<p style="color: #6b7280; font-size: 0.85rem;">No refreshments available.</p>';
            return;
        }

        let html = '';
        this.refreshments.forEach(function(item) {
            const qty = SeatsModule.cartQuantities[item.id] || 0;
            const img = item.imageUrl || 'https://images.unsplash.com/photo-1572177812156-58036aae439c?w=300';
            const itemName = item.name || item.nameOfFoodItems || 'Cinema Snack';
            html += `
                <div class="card" style="padding: 0.75rem; border: 1px solid #e5e7eb; display: flex; flex-direction: column; justify-content: space-between; transition: all 0.2s ease;">
                    <div style="display: flex; gap: 0.65rem; align-items: center;">
                        <img src="${img}" alt="${itemName}" style="width: 50px; height: 50px; object-fit: cover; border-radius: 6px;" onerror="this.src='https://images.unsplash.com/photo-1572177812156-58036aae439c?w=300'">
                        <div style="flex: 1; min-width: 0;">
                            <div style="font-weight: 700; font-size: 0.9rem; color: #1f2937; white-space: nowrap; overflow: hidden; text-overflow: ellipsis;" title="${itemName}">${itemName}</div>
                            <div style="font-size: 0.82rem; color: var(--primary-red); font-weight: 700;">Rs. ${item.price}</div>
                        </div>
                    </div>
                    <div style="display: flex; justify-content: space-between; align-items: center; margin-top: 0.75rem; padding-top: 0.5rem; border-top: 1px solid #f3f4f6;">
                        <span style="font-size: 0.75rem; color: #6b7280; text-transform: uppercase; font-weight: 600;">${item.category || 'SNACKS'}</span>
                        <div style="display: flex; align-items: center; gap: 0.4rem;">
                            <button type="button" 
                                    style="width: 26px; height: 26px; border-radius: 4px; border: 1px solid #d1d5db; background: #f9fafb; font-weight: 700; cursor: pointer; display: flex; align-items: center; justify-content: center;"
                                    onclick="SeatsModule.updateRefreshmentQty(${item.id}, -1)">-</button>
                            <span id="refreshment-qty-${item.id}" style="min-width: 20px; text-align: center; font-weight: 700; font-size: 0.9rem;">${qty}</span>
                            <button type="button" 
                                    style="width: 26px; height: 26px; border-radius: 4px; border: 1px solid #ef4444; background: #fee2e2; color: #dc2626; font-weight: 700; cursor: pointer; display: flex; align-items: center; justify-content: center;"
                                    onclick="SeatsModule.updateRefreshmentQty(${item.id}, 1)">+</button>
                        </div>
                    </div>
                </div>
            `;
        });
        container.innerHTML = html;
    },

    /**
     * updateRefreshmentQty()
     * Handles (+) and (-) quantity buttons for cinema snacks.
     */
    updateRefreshmentQty: function(productId, delta) {
        const currentQty = this.cartQuantities[productId] || 0;
        const newQty = Math.max(0, currentQty + delta);
        if (newQty === 0) {
            delete this.cartQuantities[productId];
        } else {
            this.cartQuantities[productId] = newQty;
        }

        const qtyEl = document.getElementById('refreshment-qty-' + productId);
        if (qtyEl) {
            qtyEl.textContent = newQty;
        }

        // Calculate new refreshments total
        let total = 0;
        const selectedSummary = [];
        this.refreshments.forEach(function(item) {
            const q = SeatsModule.cartQuantities[item.id] || 0;
            if (q > 0) {
                total += (q * item.price);
                const itemName = item.name || item.nameOfFoodItems || 'Snack';
                selectedSummary.push(`${itemName} x${q}`);
            }
        });
        this.refreshmentTotal = total;

        // Update badge and text in summary
        const badge = document.getElementById('refreshmentSummaryBadge');
        if (badge) {
            badge.textContent = `Snacks Total: Rs. ${total}`;
            badge.style.background = total > 0 ? '#ecfdf5' : '#f9fafb';
            badge.style.color = total > 0 ? '#059669' : '#6b7280';
        }

        const summaryText = document.getElementById('refreshmentSummaryText');
        const listText = document.getElementById('selectedRefreshmentList');
        if (summaryText && listText) {
            if (selectedSummary.length > 0) {
                summaryText.style.display = 'block';
                listText.textContent = selectedSummary.join(', ');
            } else {
                summaryText.style.display = 'none';
            }
        }

        const foodBreakdown = document.getElementById('breakdownFoodTotal');
        if (foodBreakdown) {
            foodBreakdown.textContent = `Rs. ${total}`;
        }

        // Update overall summary price
        this.updateSummary();
    },

    /**
     * updateSummary()
     * 
     * WHAT IT DOES:
     * Calculates live total price (seatCount * ticketPrice + refreshmentTotal) and updates:
     *  - Seats Selected counter ("X / Y")
     *  - Comma-separated list of selected seat codes (e.g., "A1, A2")
     *  - Live total ticket & food price display (e.g., "Rs. 440")
     *  - "Proceed to Payment" button enable/disable state
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR5 requirement: "show a live total price, and a Proceed to Payment button".
     */
    updateSummary: function() {
        const countSpan = document.getElementById('selectedSeatCount');
        const listSpan = document.getElementById('selectedSeatList');
        const priceSpan = document.getElementById('selectedTotalPrice');
        const btnProceed = document.getElementById('btnProceedPayment');
        const ticketBreakdown = document.getElementById('breakdownTicketTotal');
        const foodBreakdown = document.getElementById('breakdownFoodTotal');

        const selectedCount = this.selectedSeats.length;
        const ticketTotal = selectedCount * this.ticketPrice;
        const grandTotal = ticketTotal + (this.refreshmentTotal || 0);

        if (countSpan) {
            countSpan.textContent = `${selectedCount} / ${this.seatQuota}`;
        }

        if (listSpan) {
            listSpan.textContent = selectedCount > 0 ? this.selectedSeats.join(', ') : 'None';
        }

        if (ticketBreakdown) {
            ticketBreakdown.textContent = 'Rs. ' + ticketTotal;
        }

        if (foodBreakdown) {
            foodBreakdown.textContent = 'Rs. ' + (this.refreshmentTotal || 0);
        }

        if (priceSpan) {
            priceSpan.textContent = 'Rs. ' + grandTotal;
        }

        if (btnProceed) {
            // Button is enabled ONLY when the exact chosen quota has been selected
            const isQuotaFulfilled = (selectedCount === this.seatQuota && this.seatQuota > 0);
            btnProceed.disabled = !isQuotaFulfilled;
            btnProceed.style.opacity = isQuotaFulfilled ? '1' : '0.55';

            if (isQuotaFulfilled) {
                btnProceed.textContent = `Proceed to Payment (${selectedCount} Seats) ➔`;
            } else if (selectedCount > 0) {
                const remaining = this.seatQuota - selectedCount;
                btnProceed.textContent = `Select ${remaining} more seat${remaining > 1 ? 's' : ''}`;
            } else {
                btnProceed.textContent = `Select ${this.seatQuota} Seat${this.seatQuota > 1 ? 's' : ''} to Proceed ➔`;
            }
        }
    },

    /**
     * proceedToCheckout()
     * 
     * WHAT IT DOES:
     * 1. Validates that selected seat count matches chosen quota.
     * 2. Checks user authentication (redirects to login if not signed in).
     * 3. Calls POST /api/bookings/hold to perform real-time Double-Booking Concurrency Validation.
     * 4. If seats are free: saves bookingDraft into sessionStorage and navigates to payment.html.
     * 5. If seats are double-booked (HTTP 409): displays error toast and re-fetches seat grid.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR5 double-booking prevention requirement:
     * "POST /api/bookings/hold that validates the chosen seats are still free."
     */
    proceedToCheckout: function() {
        // Step 1: Validate quota fulfillment
        if (this.selectedSeats.length !== this.seatQuota) {
            Common.showToast(
                `Please select all ${this.seatQuota} seats before proceeding.`,
                'warning'
            );
            return;
        }

        // Step 2: FR2 Authentication Check
        const user = Common.getUser();
        if (!user) {
            Common.showToast('Please sign in to proceed with booking.', 'info');
            sessionStorage.setItem('pendingShowId', this.currentShowId);
            sessionStorage.setItem('pendingSeats', this.selectedSeats.join(','));
            setTimeout(function() {
                window.location.href = 'login.html?redirect=booking.html';
            }, 800);
            return;
        }

        const btnProceed = document.getElementById('btnProceedPayment');
        if (btnProceed) {
            btnProceed.disabled = true;
            btnProceed.textContent = 'Verifying seat availability...';
        }

        // Step 3: Call POST /api/bookings/hold for Double-Booking Prevention
        const holdPayload = {
            showId: this.currentShowId,
            seatNumbers: this.selectedSeats.join(','),
            seatCount: this.seatQuota,
            customerId: user ? user.id : null
        };

        Common.apiCall('/api/bookings/hold', 'POST', holdPayload)
            .then(function(result) {
                // Double-booking check passed! Seats are successfully held
                Common.showToast('Seats locked successfully! Proceeding to payment...', 'success');

                // Build summary of selected refreshments (Product + RefreshmentCart)
                const foodItemsList = [];
                SeatsModule.refreshments.forEach(function(item) {
                    const q = SeatsModule.cartQuantities[item.id] || 0;
                    if (q > 0) {
                        const itemName = item.name || item.nameOfFoodItems || 'Snack';
                        foodItemsList.push(`${itemName} (x${q})`);
                    }
                });
                const foodSummaryStr = foodItemsList.join(', ');

                // Save complete booking draft into sessionStorage for payment.html (FR7)
                const bookingDraft = {
                    showId: SeatsModule.currentShowId,
                    movieName: SeatsModule.showMetadata.movieName || '',
                    theatreName: SeatsModule.showMetadata.theatreName || '',
                    theatreLocation: SeatsModule.showMetadata.theatreLocation || '',
                    showTime: SeatsModule.showMetadata.showTime || '',
                    showDate: SeatsModule.showMetadata.showDate || '',
                    format: SeatsModule.showMetadata.format || '2D',
                    seatNumbers: SeatsModule.selectedSeats.join(','),
                    seatCount: SeatsModule.selectedSeats.length,
                    ticketPrice: SeatsModule.ticketPrice,
                    ticketTotal: SeatsModule.selectedSeats.length * SeatsModule.ticketPrice,
                    foodAmount: SeatsModule.refreshmentTotal || 0,
                    foodSummary: foodSummaryStr,
                    foodItems: foodItemsList,
                    grandTotal: (SeatsModule.selectedSeats.length * SeatsModule.ticketPrice) + (SeatsModule.refreshmentTotal || 0)
                };

                sessionStorage.setItem('bookingDraft', JSON.stringify(bookingDraft));

                // Navigate to payment page
                setTimeout(function() {
                    window.location.href = 'payment.html';
                }, 600);
            })
            .catch(function(err) {
                // Step 4: Handle Double-Booking Collision (HTTP 409 Conflict)
                console.error("Seat hold failed / double booking detected:", err);

                const errorMsg = err.message || 'One or more selected seats were just booked by another customer. Please choose different seats.';
                Common.showToast(errorMsg, 'error');

                // Re-fetch seat layout so colliding seats turn grey/booked on screen
                SeatsModule.loadSeatMap(SeatsModule.currentShowId, 'seatMapContainer');
            });
    }
};

// Expose module globally for inline onclick handlers
window.SeatsModule = SeatsModule;
