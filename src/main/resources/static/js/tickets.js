// ============================================================================
// FR number(s) implemented here: FR9 (Ticket Delivery/Print),
//                                FR10 (Ticket Cancellation & Refund Policy)
// Description: TicketsModule managing cinema admission pass presentation,
//              Upcoming vs Cancelled booking sections, pre-cancellation refund
//              calculation modal, QR code generation, and multi-channel sharing.
// ============================================================================

/*
 * ============================================================================
 * HOW FR10 WORKS (VIVA EXPLANATION):
 * ----------------------------------------------------------------------------
 * 1. UPCOMING VS CANCELLED SECTIONS:
 *    - "My Bookings" organizes customer reservations into two distinct views:
 *      (a) UPCOMING SCREENINGS: Confirmed active tickets with QR passes, sharing
 *          options, print buttons, and cancellation triggers.
 *      (b) CANCELLED & REFUNDED HISTORY: Shows cancelled reservations with
 *          subdued grey styling, refund amounts credited, and cancellation dates.
 * 
 * 2. CANCELLATION & REFUND POLICY CONSTANT TABLE:
 *    - > 24 hours before show    : 90% Refund (10% nominal fee)
 *    - 2 to 24 hours before show : 50% Refund (50% fee)
 *    - < 2 hours before show     : 0% (Cancellation blocked)
 * 
 * 3. REFUND CALCULATION BEFORE CONFIRMING (FR10 REQUIREMENT):
 *    - Clicking "Cancel Ticket" opens a modal dialog.
 *    - The frontend calls GET /api/tickets/{id}/cancel/preview to compute the
 *      hours remaining and exact refund amount.
 *    - The user inspects the net refund (e.g. Rs. 396) BEFORE making a final choice.
 * 
 * 4. SEAT REALLOCATION:
 *    - Upon confirmation (POST /api/tickets/{id}/cancel), the status changes to
 *      "CANCELLED", immediately freeing the seats for other cinema guests to book!
 * ============================================================================
 */

/**
 * TicketsModule
 * 
 * WHAT IT DOES:
 * Coordinates admission ticket rendering, section filtering (Upcoming vs Cancelled),
 * refund preview calculations, policy cancellations, and multi-channel delivery.
 * 
 * WHY IT IS NEEDED:
 * Fulfills Functional Requirements FR9 and FR10.
 */
const TicketsModule = {

    allBookingsData: [],          // Cached bookings with nested tickets
    activeSection: 'UPCOMING',    // 'UPCOMING', 'CANCELLED', 'ALL'
    pendingCancelId: null,        // ID currently selected for cancellation

    /**
     * init()
     * 
     * WHAT IT DOES:
     * Checks user login, verifies query parameters, and loads bookings.
     */
    init: function() {
        console.log(">>> TicketsModule: Initialized for FR9 and FR10.");

        const user = Common.getUser();
        if (!user) {
            Common.showToast('Please sign in to view your tickets', 'info');
            setTimeout(function() { 
                window.location.href = 'login.html?redirect=tickets.html'; 
            }, 800);
            return;
        }

        const params = new URLSearchParams(window.location.search);
        if (params.has('bookingId')) {
            const bookingId = params.get('bookingId');
            // Show new booking confirmation banner
            const banner = document.getElementById('bookingSuccessBanner');
            if (banner) banner.style.display = 'block';

            this.activeSection = 'UPCOMING';
            this.loadSingleBooking(bookingId);
        } else {
            this.loadCustomerBookings(user.id);
        }
    },

    /**
     * generateQrSvg()
     * 
     * WHAT IT DOES:
     * Programmatically generates an SVG QR-style placeholder code with
     * corner finder squares and deterministic data blocks.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR9 requirement: "ticket card with a generated QR-style placeholder".
     * 
     * @param {string} payload Text encoded in the QR representation
     * @return {string} SVG markup string
     */
    generateQrSvg: function(payload) {
        let hash = 0;
        const text = payload || "CINEMAHUB-PASS";
        for (let i = 0; i < text.length; i++) {
            hash = ((hash << 5) - hash) + text.charCodeAt(i);
            hash |= 0;
        }

        const size = 17;
        const cellSize = 6;
        const svgDim = size * cellSize;

        let rects = '';
        const addCell = function(x, y) {
            rects += `<rect x="${x * cellSize}" y="${y * cellSize}" width="${cellSize}" height="${cellSize}" fill="#1f2937" />`;
        };

        // Draw standard QR 7x7 Finder Patterns at 3 corners
        const drawFinderPattern = function(startX, startY) {
            for (let r = 0; r < 7; r++) {
                for (let c = 0; c < 7; c++) {
                    const isBorder = (r === 0 || r === 6 || c === 0 || c === 6);
                    const isCenter = (r >= 2 && r <= 4 && c >= 2 && c <= 4);
                    if (isBorder || isCenter) {
                        addCell(startX + c, startY + r);
                    }
                }
            }
        };

        drawFinderPattern(0, 0);                 // Top-Left
        drawFinderPattern(size - 7, 0);          // Top-Right
        drawFinderPattern(0, size - 7);          // Bottom-Left

        // Timing patterns
        for (let i = 8; i < size - 8; i += 2) {
            addCell(i, 6);
            addCell(6, i);
        }

        // Fill data matrix deterministically
        for (let r = 0; r < size; r++) {
            for (let c = 0; c < size; c++) {
                const inTL = (r < 8 && c < 8);
                const inTR = (r < 8 && c >= size - 8);
                const inBL = (r >= size - 8 && c < 8);
                if (inTL || inTR || inBL) continue;

                const bit = Math.abs(Math.sin((r * size + c) + hash) * 10000) % 1;
                if (bit > 0.48) {
                    addCell(c, r);
                }
            }
        }

        return `
            <svg class="qr-code-placeholder" viewBox="0 0 ${svgDim} ${svgDim}" xmlns="http://www.w3.org/2000/svg">
                <rect width="${svgDim}" height="${svgDim}" fill="#ffffff" />
                ${rects}
            </svg>
        `;
    },

    /**
     * loadSingleBooking()
     * 
     * WHAT IT DOES:
     * Fetches tickets for a newly confirmed booking ID and renders admission passes.
     */
    loadSingleBooking: function(bookingId) {
        const container = document.getElementById('ticketsContainer');
        if (!container) return;

        container.innerHTML = '<p style="text-align: center; color: #6b7280; padding: 2rem;">Loading admission tickets...</p>';

        Common.apiCall('/api/tickets/booking/' + bookingId)
            .then(function(data) {
                TicketsModule.allBookingsData = [data];
                TicketsModule.updateSectionCounters();
                TicketsModule.renderActiveSection();
            })
            .catch(function(err) {
                console.error("Error loading booking:", err);
                container.innerHTML = '<p style="color: red; text-align: center; padding: 2rem;">Could not load booking details.</p>';
            });
    },

    /**
     * loadCustomerBookings()
     * 
     * WHAT IT DOES:
     * Fetches all bookings placed by the customer, loads tickets for each,
     * and organizes them into Upcoming and Cancelled sections.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR10 requirement: "'My Bookings' list with Upcoming and Cancelled sections".
     */
    loadCustomerBookings: function(customerId) {
        const container = document.getElementById('ticketsContainer');
        if (!container) return;

        container.innerHTML = Common.renderSpinner ? Common.renderSpinner('Loading your booking history...') : '<p style="text-align: center; color: #6b7280; padding: 2.5rem 1rem;">Loading your booking history...</p>';

        Common.apiCall('/api/tickets/customer/' + customerId)
            .then(function(bookings) {
                if (!bookings || bookings.length === 0) {
                    TicketsModule.allBookingsData = [];
                    TicketsModule.updateSectionCounters();
                    container.innerHTML = Common.renderEmptyState ?
                        Common.renderEmptyState(
                            '🎟️',
                            'No Movie Bookings Found',
                            "You haven't booked any cinema tickets yet. Explore current blockbuster screenings in your area and reserve your seats!",
                            '<a href="index.html" class="btn-red">🎬 Browse Movies & Shows</a>'
                        ) :
                        `
                        <div class="empty-state">
                            <div class="empty-state-icon">🎟️</div>
                            <h3 class="empty-state-title">No Movie Bookings Found</h3>
                            <p class="empty-state-desc">You haven't booked any cinema tickets yet.</p>
                            <a href="index.html" class="btn-red">Browse Movies</a>
                        </div>
                    `;
                    return;
                }

                // Fetch tickets for each booking asynchronously
                const promises = bookings.map(function(b) {
                    return Common.apiCall('/api/tickets/booking/' + b.id);
                });

                Promise.all(promises)
                    .then(function(results) {
                        TicketsModule.allBookingsData = results;
                        TicketsModule.updateSectionCounters();
                        TicketsModule.renderActiveSection();
                    })
                    .catch(function(err) {
                        console.error("Error loading nested tickets:", err);
                        container.innerHTML = '<p style="color: red; text-align: center; padding: 2rem;">Could not load booking details.</p>';
                    });
            })
            .catch(function(err) {
                console.error("Error loading customer bookings:", err);
                container.innerHTML = '<p style="color: red; text-align: center; padding: 2rem;">Could not load bookings from server.</p>';
            });
    },

    /**
     * updateSectionCounters()
     * 
     * WHAT IT DOES:
     * Counts active vs cancelled bookings and updates the tab badge numbers.
     */
    updateSectionCounters: function() {
        let upcoming = 0;
        let cancelled = 0;

        this.allBookingsData.forEach(function(item) {
            const b = item.booking;
            const status = (b && b.status ? b.status : '').toUpperCase();
            if (status === 'CANCELLED') {
                cancelled++;
            } else {
                upcoming++;
            }
        });

        const elUp = document.getElementById('countUpcoming');
        const elCan = document.getElementById('countCancelled');
        if (elUp) elUp.textContent = upcoming;
        if (elCan) elCan.textContent = cancelled;
    },

    /**
     * switchSection()
     * 
     * WHAT IT DOES:
     * Switches between Upcoming, Cancelled, and All sections.
     * 
     * @param {string} section 'UPCOMING', 'CANCELLED', or 'ALL'
     */
    switchSection: function(section) {
        this.activeSection = section;

        // Update tab buttons
        const btnUp = document.getElementById('tabUpcoming');
        const btnCan = document.getElementById('tabCancelled');
        const btnAll = document.getElementById('tabAll');

        if (btnUp) btnUp.classList.toggle('active', section === 'UPCOMING');
        if (btnCan) btnCan.classList.toggle('active', section === 'CANCELLED');
        if (btnAll) btnAll.classList.toggle('active', section === 'ALL');

        this.renderActiveSection();
    },

    /**
     * renderActiveSection()
     * 
     * WHAT IT DOES:
     * Filters cached bookings according to activeSection and injects ticket cards.
     */
    renderActiveSection: function() {
        const container = document.getElementById('ticketsContainer');
        if (!container) return;

        let filtered = [];

        if (this.activeSection === 'UPCOMING') {
            filtered = this.allBookingsData.filter(function(item) {
                const status = (item.booking && item.booking.status ? item.booking.status : '').toUpperCase();
                return status !== 'CANCELLED';
            });
        } else if (this.activeSection === 'CANCELLED') {
            filtered = this.allBookingsData.filter(function(item) {
                const status = (item.booking && item.booking.status ? item.booking.status : '').toUpperCase();
                return status === 'CANCELLED';
            });
        } else {
            filtered = this.allBookingsData;
        }

        if (filtered.length === 0) {
            const emptyLabel = this.activeSection === 'UPCOMING' ? 'No upcoming movie screenings.' :
                              (this.activeSection === 'CANCELLED' ? 'No cancelled bookings.' : 'No bookings found.');
            container.innerHTML = Common.renderEmptyState ?
                Common.renderEmptyState(
                    '🎫',
                    emptyLabel,
                    'Browse our current cinema lineup to reserve seats.',
                    '<a href="index.html" class="btn-red">Browse Movies</a>'
                ) :
                `
                <div class="empty-state">
                    <p style="font-size: 1.15rem; margin-bottom: 0.5rem; color: #374151;">${emptyLabel}</p>
                    <p style="font-size: 0.88rem;">Browse our current cinema lineup to reserve seats.</p>
                    <a href="index.html" class="btn-red">Browse Movies</a>
                </div>
            `;
            return;
        }

        container.innerHTML = '';
        filtered.forEach(function(item) {
            TicketsModule.renderBookingPasses(item.booking, item.tickets, container);
        });

        // Apply translations to tickets & action buttons (FR11)
        if (window.LanguageModule) {
            window.LanguageModule.applyLanguage();
        }
    },

    /**
     * renderBookingPasses()
     * 
     * WHAT IT DOES:
     * Generates HTML for each individual cinema admission pass under a booking.
     * If tickets array is empty, synthesizes passes from booking metadata.
     */
    renderBookingPasses: function(booking, tickets, container) {
        if (!booking) return;

        const isCancelled = (booking.status || '').toUpperCase() === 'CANCELLED';
        const movieName = (booking.show && booking.show.movie) ? booking.show.movie.movieName : (tickets && tickets[0] ? tickets[0].movieName : 'Movie');
        const theatreName = (booking.show && booking.show.theatre) ? booking.show.theatre.name : (tickets && tickets[0] ? tickets[0].theatreName : 'Cinema Theatre');
        const screenName = (booking.show && booking.show.screenName) ? booking.show.screenName : (tickets && tickets[0] ? tickets[0].screenName : 'Screen 1');
        const format = (booking.show && booking.show.format) ? booking.show.format : (tickets && tickets[0] ? tickets[0].formatType : '2D');
        const showDate = (booking.show && booking.show.showDate) ? booking.show.showDate : 'Today';
        const showTime = (booking.show && booking.show.showTime) ? booking.show.showTime : (tickets && tickets[0] ? tickets[0].timing : 'Showtime');

        // Resilient pass synthesis: if tickets is null or empty, create tickets from booking.seatNumbers
        if (!tickets || tickets.length === 0) {
            const seats = (booking.seatNumbers || 'A1').split(',').map(function(s) { return s.trim(); });
            tickets = seats.map(function(s, idx) {
                return {
                    id: booking.id * 100 + idx + 1,
                    ticketNumber: 'TKT-' + (booking.bookingNumber || booking.id) + '-' + s,
                    seatNumber: s,
                    movieName: movieName,
                    theatreName: theatreName,
                    screenName: screenName,
                    formatType: format,
                    timing: showTime,
                    price: booking.totalAmount ? Math.round((booking.totalAmount / Math.max(1, seats.length)) * 100) / 100 : 220,
                    status: isCancelled ? 'CANCELLED' : 'ACTIVE'
                };
            });
        }

        const bookingGroup = document.createElement('div');
        bookingGroup.style.marginBottom = '2.5rem';

        bookingGroup.innerHTML = `
            <div class="no-print" style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.75rem; flex-wrap: wrap; gap: 0.5rem;">
                <div>
                    <span style="font-size: 0.82rem; color: #6b7280; font-weight: 700;">
                        BOOKING CODE: <span style="color: var(--primary-red);">${booking.bookingNumber}</span>
                    </span>
                    <span style="color: #cbd5e1; margin: 0 0.5rem;">|</span>
                    <span style="font-size: 0.82rem; color: #6b7280;">
                        ${tickets.length} Admission Pass${tickets.length > 1 ? 'es' : ''} • Booked: ${booking.bookingTime || 'Recently'}
                    </span>
                </div>
                <div>
                    <span class="ticket-status-badge ${isCancelled ? 'status-cancelled' : 'status-confirmed'}">
                        ${isCancelled ? 'CANCELLED (REFUNDED)' : 'CONFIRMED'}
                    </span>
                </div>
            </div>
        `;

        tickets.forEach(function(t) {
            const passEl = document.createElement('div');
            passEl.className = 'cinema-ticket-pass ' + (isCancelled ? 'cancelled' : '');

            const qrPayload = `CINEMAHUB:${t.ticketNumber}:${t.seatNumber}:${movieName}`;
            const qrSvg = TicketsModule.generateQrSvg(qrPayload);

            const actionButtons = isCancelled ? `
                <span style="color: #6b7280; font-size: 0.85rem; font-style: italic;">
                    Booking cancelled. Refund processed to original payment method. Seats freed.
                </span>
            ` : `
                <button type="button" class="btn-outline-red" onclick="TicketsModule.sendTicket(${t.id}, 'EMAIL')" data-i18n="btn_send_email" style="padding: 0.45rem 0.85rem; font-size: 0.85rem;">
                    📧 Email Ticket
                </button>
                <button type="button" class="btn-outline-red" onclick="TicketsModule.sendTicket(${t.id}, 'WHATSAPP')" data-i18n="btn_send_whatsapp" style="padding: 0.45rem 0.85rem; font-size: 0.85rem;">
                    💬 WhatsApp Ticket
                </button>
                <button type="button" class="btn-outline-red" onclick="TicketsModule.sendTicket(${t.id}, 'SMS')" data-i18n="btn_send_sms" style="padding: 0.45rem 0.85rem; font-size: 0.85rem;">
                    📱 SMS Ticket
                </button>
                <button type="button" class="btn-red" onclick="window.print()" data-i18n="btn_download_ticket" style="padding: 0.45rem 0.95rem; font-size: 0.85rem;">
                    🖨️ Download / Print
                </button>
                <button type="button" class="btn-logout-header" onclick="TicketsModule.openCancelModal(${booking.id})" data-i18n="btn_cancel_booking" style="border-color: #dc2626; color: #dc2626; padding: 0.45rem 0.85rem; font-size: 0.85rem; margin-left: auto;">
                    Cancel Booking
                </button>
            `;

            passEl.innerHTML = `
                <!-- Main Ticket Stub -->
                <div class="ticket-main-stub">
                    <div style="display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 0.6rem; flex-wrap: wrap; gap: 0.5rem;">
                        <div>
                            <span class="badge-format" style="background: ${format === '3D' ? '#b91c1c' : '#4b5563'}; color: #fff; padding: 2px 7px; border-radius: 4px; font-size: 0.75rem; font-weight: 700;">
                                ${format} CINEMA EXPERIENCE
                            </span>
                            <h3 style="color: var(--primary-red); font-size: 1.4rem; font-weight: 800; margin: 0.35rem 0 0.15rem 0;">
                                ${movieName}
                            </h3>
                            <p style="color: #6b7280; font-size: 0.88rem; margin: 0;">
                                🏛️ ${theatreName} (${screenName})
                            </p>
                        </div>
                        <div style="text-align: right;">
                            <span style="font-size: 0.78rem; color: #6b7280; display: block;">ADMISSION PRICE</span>
                            <strong style="font-size: 1.2rem; color: #1f2937;">Rs. ${t.price}</strong>
                        </div>
                    </div>

                    <!-- Date, Time and Seat Highlight Grid -->
                    <div style="display: grid; grid-template-columns: repeat(auto-fit, minmax(130px, 1fr)); gap: 0.75rem; background: #fdf2f2; padding: 0.75rem 1rem; border-radius: var(--radius-sm); border: 1px solid #fee2e2; margin-bottom: 0.75rem;">
                        <div>
                            <span style="font-size: 0.75rem; color: #7f1d1d; display: block; font-weight: 700;">SCREENING DATE</span>
                            <strong style="font-size: 0.95rem; color: #1f2937;">📅 ${showDate}</strong>
                        </div>
                        <div>
                            <span style="font-size: 0.75rem; color: #7f1d1d; display: block; font-weight: 700;">SHOW TIME</span>
                            <strong style="font-size: 0.95rem; color: #1f2937;">⏱️ ${showTime}</strong>
                        </div>
                        <div>
                            <span style="font-size: 0.75rem; color: #7f1d1d; display: block; font-weight: 700;">RESERVED SEAT</span>
                            <strong style="font-size: 1.15rem; color: var(--primary-red); font-weight: 900;">🎟️ Seat: ${t.seatNumber}</strong>
                        </div>
                    </div>

                    <div style="display: flex; justify-content: space-between; font-size: 0.82rem; color: #6b7280; flex-wrap: wrap; gap: 0.5rem;">
                        <span>Ticket Number: <strong>${t.ticketNumber}</strong></span>
                        <span>Booking Ref: <strong>${booking.bookingNumber}</strong></span>
                        <span>Status: <strong style="color: ${isCancelled ? '#dc2626' : '#059669'};">${t.status}</strong></span>
                    </div>

                    <!-- Action Buttons for FR9 & FR10 (Hidden during print) -->
                    <div class="ticket-actions-row no-print">
                        ${actionButtons}
                    </div>
                </div>

                <!-- Perforated Tear Notch Divider -->
                <div class="ticket-divider-notch">
                    <div class="notch-top"></div>
                    <div class="notch-line"></div>
                    <div class="notch-bottom"></div>
                </div>

                <!-- Right Turnstile Scan Stub with Generated QR Code -->
                <div class="ticket-qr-stub">
                    <span style="font-size: 0.72rem; color: #6b7280; font-weight: 700; letter-spacing: 1px; margin-bottom: 0.4rem;">
                        GATE ENTRY PASS
                    </span>

                    <!-- Generated QR-style placeholder SVG -->
                    ${qrSvg}

                    <span style="font-size: 0.75rem; font-weight: 700; color: #1f2937; margin-top: 0.2rem;">
                        SCAN AT TURNSTILE
                    </span>

                    <div class="barcode-strip">
                        ||| | |||| | || ||||| |
                    </div>

                    <span style="font-size: 0.72rem; background: #e2e8f0; color: #475569; padding: 2px 8px; border-radius: 9999px; font-weight: 800; margin-top: 0.5rem;">
                        ADMIT ONE
                    </span>
                </div>
            `;

            bookingGroup.appendChild(passEl);
        });

        container.appendChild(bookingGroup);
    },

    /**
     * openCancelModal()
     * 
     * WHAT IT DOES:
     * Calls GET /api/tickets/{id}/cancel/preview and displays a confirmation modal
     * showing the exact refund amount and policy tier BEFORE confirming.
     * 
     * WHY IT IS NEEDED:
     * Fulfills exact FR10 requirement:
     * "a Cancel button that opens a confirmation modal showing the refund amount BEFORE confirming."
     * 
     * @param {number} id Booking ID or Ticket ID
     */
    openCancelModal: function(id) {
        this.pendingCancelId = id;

        const modal = document.getElementById('cancelModal');
        const content = document.getElementById('cancelModalContent');
        if (!modal || !content) return;

        modal.style.display = 'flex';
        modal.classList.add('active');
        content.innerHTML = '<p style="color: #6b7280; padding: 1.5rem 0; text-align: center;">Calculating refund under cancellation policy...</p>';

        Common.apiCall(`/api/tickets/${id}/cancel/preview`)
            .then(function(preview) {
                const canCancel = preview.canCancel;
                const hoursLeft = preview.hoursRemaining;

                let html = `
                    <div style="background: #fdf2f2; border: 1px solid #fee2e2; border-radius: var(--radius-sm); padding: 0.85rem 1rem; margin-bottom: 1rem;">
                        <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.35rem;">
                            <strong style="color: var(--primary-red); font-size: 1.1rem;">
                                ${preview.movieName}
                            </strong>
                            <span style="font-size: 0.8rem; background: #fff; padding: 2px 6px; border-radius: 4px; font-weight: 700; color: #7f1d1d;">
                                ${preview.showDate} • ${preview.showTime}
                            </span>
                        </div>
                        <p style="color: #6b7280; font-size: 0.85rem; margin: 0;">
                            🏛️ ${preview.theatreName} | Seats: <strong>${preview.seatNumbers}</strong>
                        </p>
                    </div>

                    <!-- Policy Tier Evaluation -->
                    <div style="margin-bottom: 1.25rem;">
                        <span style="font-size: 0.8rem; color: #6b7280; display: block; margin-bottom: 2px;">
                            TIME UNTIL SHOWTIME:
                        </span>
                        <strong style="font-size: 1.05rem; color: #1f2937;">
                            ⏱️ ${hoursLeft > 0 ? hoursLeft + ' hours remaining' : 'Showtime passed'}
                        </strong>
                        <div style="margin-top: 0.35rem;">
                            <span style="font-size: 0.82rem; background: ${canCancel ? '#ecfdf5' : '#fee2e2'}; color: ${canCancel ? '#065f46' : '#991b1b'}; padding: 0.2rem 0.6rem; border-radius: 4px; font-weight: 700;">
                                ${preview.policyTier}
                            </span>
                        </div>
                    </div>

                    <!-- Itemized Financial Breakdown -->
                    <div style="background: #f9fafb; border: 1px solid #e5e7eb; border-radius: var(--radius-sm); padding: 1rem; margin-bottom: 1.25rem; font-size: 0.9rem;">
                        <div style="display: flex; justify-content: space-between; margin-bottom: 0.4rem;">
                            <span style="color: #4b5563;">Original Amount Paid:</span>
                            <strong>Rs. ${preview.originalAmount}</strong>
                        </div>
                        <div style="display: flex; justify-content: space-between; margin-bottom: 0.4rem; color: #dc2626;">
                            <span>Cancellation Retention Fee:</span>
                            <span>- Rs. ${preview.cancellationFee} (${100 - preview.refundPercentage}%)</span>
                        </div>
                        <div style="display: flex; justify-content: space-between; font-size: 1.15rem; color: #059669; font-weight: 800; border-top: 2px solid #e5e7eb; padding-top: 0.5rem; margin-top: 0.5rem;">
                            <span>Net Refund Credited:</span>
                            <span>Rs. ${preview.refundAmount} (${preview.refundPercentage}%)</span>
                        </div>
                        <div style="font-size: 0.78rem; color: #6b7280; margin-top: 0.35rem;">
                            ✓ Credited instantly to original payment method.
                        </div>
                    </div>
                `;

                if (!canCancel) {
                    html += `
                        <div style="background: #fee2e2; border: 1px solid #f87171; color: #991b1b; padding: 0.75rem; border-radius: var(--radius-sm); margin-bottom: 1rem; font-size: 0.88rem;">
                            ❌ <strong>Cancellation Blocked:</strong> ${preview.message}
                        </div>
                        <div style="display: flex; justify-content: flex-end;">
                            <button class="btn-outline-red" onclick="TicketsModule.closeCancelModal()" style="padding: 0.6rem 1.2rem;">
                                Close
                            </button>
                        </div>
                    `;
                } else {
                    html += `
                        <div style="display: flex; gap: 0.75rem; justify-content: flex-end; align-items: center;">
                            <button type="button" class="btn-outline-red" onclick="TicketsModule.closeCancelModal()" style="padding: 0.65rem 1.25rem;">
                                No, Keep Tickets
                            </button>
                            <button id="btnConfirmCancelModal" type="button" class="btn-red" onclick="TicketsModule.confirmCancellation(${id})" style="padding: 0.65rem 1.4rem; background: #dc2626; border-color: #dc2626;">
                                Yes, Cancel (Refund Rs. ${preview.refundAmount}) ➔
                            </button>
                        </div>
                    `;
                }

                content.innerHTML = html;
            })
            .catch(function(err) {
                const msg = typeof err === 'string' ? err : (err && err.message ? err.message : String(err));
                content.innerHTML = `<div style="background: #fee2e2; border: 1px solid #f87171; color: #991b1b; padding: 0.75rem; border-radius: var(--radius-sm); margin-bottom: 1rem;">
                    ❌ <strong>Refund Calculation Error:</strong> ${msg}
                </div>
                <div style="display: flex; justify-content: flex-end;">
                    <button class="btn-outline-red" onclick="TicketsModule.closeCancelModal()" style="padding: 0.6rem 1.2rem;">Close</button>
                </div>`;
            });
    },

    closeCancelModal: function() {
        const modal = document.getElementById('cancelModal');
        if (modal) {
            modal.style.display = 'none';
            modal.classList.remove('active');
        }
    },

    /**
     * confirmCancellation()
     * 
     * WHAT IT DOES:
     * Dispatches POST /api/tickets/{id}/cancel to execute cancellation,
     * free reserved seats, and log the refund record.
     */
    confirmCancellation: function(id) {
        const btn = document.getElementById('btnConfirmCancelModal');
        if (btn) {
            btn.disabled = true;
            btn.textContent = 'Processing Cancellation...';
        }

        Common.apiCall(`/api/tickets/${id}/cancel`, 'POST')
            .then(function(res) {
                TicketsModule.closeCancelModal();
                Common.showToast(`Booking cancelled! Refund of Rs. ${res.refundAmount} credited. Seats ${res.seatsFreed} freed.`, 'success');

                // Refresh bookings to show updated Upcoming and Cancelled tabs
                const user = Common.getUser();
                if (user) {
                    TicketsModule.activeSection = 'CANCELLED';
                    setTimeout(function() {
                        TicketsModule.loadCustomerBookings(user.id);
                        TicketsModule.switchSection('CANCELLED');
                    }, 800);
                }
            })
            .catch(function(err) {
                const errorMsg = typeof err === 'string' ? err : (err && err.message ? err.message : 'Unable to complete cancellation.');
                Common.showToast('Cancellation error: ' + errorMsg, 'error');
                if (btn) {
                    btn.disabled = false;
                    btn.textContent = 'Confirm Cancellation';
                }
            });
    },

    /**
     * sendTicket()
     * 
     * WHAT IT DOES:
     * Simulates ticket transmission via EMAIL, WHATSAPP, or SMS.
     * 
     * @param {number} ticketId Primary key of ticket
     * @param {string} channel 'EMAIL', 'WHATSAPP', 'SMS'
     */
    sendTicket: function(ticketId, channel) {
        const channelName = channel.toUpperCase();
        Common.showToast(`Dispatching ticket via ${channelName}...`, 'info');

        Common.apiCall(`/api/tickets/${ticketId}/send?channel=${channelName}`, 'POST')
            .then(function(res) {
                Common.showToast(res.message, 'success');
            })
            .catch(function(err) {
                const errorMsg = typeof err === 'string' ? err : (err && err.message ? err.message : 'Delivery dispatch failed.');
                Common.showToast('Transmission failed: ' + errorMsg, 'error');
            });
    },

    /**
     * openOutboxModal()
     * 
     * WHAT IT DOES:
     * Fetches GET /api/tickets/outbox and opens modal displaying logged dispatches.
     */
    openOutboxModal: function() {
        const modal = document.getElementById('outboxModal');
        const content = document.getElementById('outboxModalContent');
        if (!modal || !content) return;

        modal.style.display = 'flex';
        modal.classList.add('active');
        content.innerHTML = '<p style="color: #6b7280;">Loading outbox database records...</p>';

        Common.apiCall('/api/tickets/outbox')
            .then(function(messages) {
                if (!messages || messages.length === 0) {
                    content.innerHTML = `
                        <div style="text-align: center; padding: 2rem; color: #6b7280;">
                            <p>No messages have been dispatched yet.</p>
                            <p style="font-size: 0.85rem;">Click "Send via Email" or "Send via WhatsApp" on any ticket to simulate delivery!</p>
                        </div>
                    `;
                    return;
                }

                let html = '<div style="display: flex; flex-direction: column; gap: 0.75rem;">';
                messages.slice(0, 10).forEach(function(m) {
                    const channelIcon = m.channel === 'EMAIL' ? '📧' : (m.channel === 'WHATSAPP' ? '💬' : '📱');
                    html += `
                        <div style="background: #f9fafb; border: 1px solid #e5e7eb; border-radius: var(--radius-sm); padding: 0.85rem;">
                            <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.35rem;">
                                <div>
                                    <span style="font-weight: 800; color: var(--primary-red); font-size: 0.88rem;">
                                        ${channelIcon} ${m.channel}
                                    </span>
                                    <span style="font-size: 0.82rem; color: #4b5563; margin-left: 0.5rem;">
                                        To: <strong>${m.recipient}</strong>
                                    </span>
                                </div>
                                <span style="font-size: 0.75rem; background: #ecfdf5; color: #065f46; padding: 1px 6px; border-radius: 3px; font-weight: 700;">
                                    ${m.status}
                                </span>
                            </div>
                            <div style="font-size: 0.82rem; color: #6b7280; font-family: monospace; white-space: pre-wrap; background: #ffffff; padding: 0.5rem; border-radius: 4px; border: 1px solid #eee; max-height: 120px; overflow-y: auto;">
${m.messageContent}
                            </div>
                            <div style="font-size: 0.72rem; color: #9ca3af; margin-top: 0.35rem;">
                                Outbox ID #${m.id} | Timestamp: ${m.sentAt} | Ticket: ${m.ticketNumber}
                            </div>
                        </div>
                    `;
                });
                html += '</div>';
                content.innerHTML = html;
            })
            .catch(function(err) {
                content.innerHTML = '<p style="color: red;">Failed to retrieve outbox log: ' + err.message + '</p>';
            });
    },

    closeOutboxModal: function() {
        const modal = document.getElementById('outboxModal');
        if (modal) {
            modal.style.display = 'none';
            modal.classList.remove('active');
        }
    }
};

// Expose globally
window.TicketsModule = TicketsModule;
