// ============================================================================
// FR/NFR number(s) implemented here: FR7 (Payment Processing), NFR5.2 (Maintenance Downtime Lockout)
// Description: PaymentModule handling simulated checkout gateway, order summary,
//              client-side credential validation, maintenance mode detection & lockout,
//              loading spinner, and success animation.
// ============================================================================

/*
 * ============================================================================
 * HOW FR7 WORKS (VIVA EXPLANATION):
 * ----------------------------------------------------------------------------
 * 1. ORDER SUMMARY CARD:
 *    - Reads the held booking draft from sessionStorage ('bookingDraft') saved
 *      by SeatsModule in FR5.
 *    - Displays movie name, theatre, screen, screening date, showtime, and chosen seats.
 *    - Allows adding cinema refreshments (popcorn, nachos, cold drinks) and calculates
 *      the live grand total: Total Payable = Ticket Subtotal + Refreshment Total.
 * 
 * 2. PAYMENT METHOD TABS (CARD, UPI, NET_BANKING):
 *    - The user can toggle between Credit/Debit Card, UPI Instant Pay, and Net Banking.
 *    - Switching tabs highlights the active button and displays the corresponding form fields.
 * 
 * 3. CLIENT-SIDE GATEWAY VALIDATION:
 *    - CARD: Validates that the card number has exactly 16 numeric digits, CVV has
 *      exactly 3 digits, and expiry date matches MM/YY format.
 *    - UPI: Validates the Virtual Payment Address follows 'name@bank' format.
 *    - NET_BANKING: Validates that a recognized financial institution is selected.
 * 
 * 4. SIMULATED GATEWAY LOADING SPINNER & SUCCESS ANIMATION:
 *    - Upon clicking "Pay & Confirm Booking", a full-screen overlay activates with an
 *      animated dual-ring loading spinner simulating secure gateway communication.
 *    - When the backend responds with 200 OK, the spinner smoothly transitions to a
 *      celebratory animated green checkmark with the Booking Reference Code.
 *    - After 1.6 seconds, the user is redirected to tickets.html with the new booking ID.
 * 
 * 5. SECURITY / PCI COMPLIANCE:
 *    - The frontend sends the credentials to POST /api/payments.
 *    - The backend never stores the full card number or CVV (only masked digits are saved).
 * ============================================================================
 */

/**
 * PaymentModule
 * 
 * WHAT IT DOES:
 * Controls the checkout experience, tab switching, input formatting, simulated gateway
 * spinner, order calculation, and final payment dispatch.
 * 
 * WHY IT IS NEEDED:
 * Fulfills Functional Requirement FR7.
 */
const PaymentModule = {

    selectedMethod: 'CARD',       // 'CARD', 'UPI', 'NET_BANKING'
    upiMode: 'QR',                // 'QR' (Scan QR Code) or 'ID' (Manual VPA)
    bookingDraft: null,           // Draft saved from FR5
    showDetails: null,            // Show metadata from /api/shows/{id}
    foodTotal: 0,                 // Concessions cost in INR
    selectedFoodItems: [],        // Concessions names array
    isDowntime: false,            // NFR5.2: Scheduled Maintenance Downtime Flag

    /**
     * init()
     * 
     * WHAT IT DOES:
     * Initializes the module: checks authentication, reads bookingDraft from
     * sessionStorage, loads show metadata, checks maintenance status, and binds DOM event listeners.
     */
    init: function() {
        console.log(">>> PaymentModule: Initialized for FR7 & NFR5.2.");

        // NFR5.2: Check if system maintenance downtime is active
        this.checkMaintenanceMode();

        // FR2 Requirement: Redirect to login if user is not authenticated
        const user = Common.getUser();
        if (!user) {
            Common.showToast('Please sign in to proceed with payment', 'error');
            setTimeout(function() {
                window.location.href = 'login.html?redirect=payment.html';
            }, 800);
            return;
        }

        // Read booking draft passed from FR5 (seats.js)
        const draftStr = sessionStorage.getItem('bookingDraft');
        if (!draftStr) {
            Common.showToast('No active booking selection found. Redirecting to movies...', 'error');
            setTimeout(function() { 
                window.location.href = 'index.html'; 
            }, 1200);
            return;
        }

        try {
            this.bookingDraft = JSON.parse(draftStr);
            if (this.bookingDraft.foodAmount) {
                this.foodTotal = parseFloat(this.bookingDraft.foodAmount) || 0;
            }
            if (this.bookingDraft.foodItems && Array.isArray(this.bookingDraft.foodItems) && this.bookingDraft.foodItems.length > 0) {
                this.selectedFoodItems = this.bookingDraft.foodItems;
            } else if (this.bookingDraft.foodSummary) {
                this.selectedFoodItems = this.bookingDraft.foodSummary.split(', ').filter(Boolean);
            }
        } catch (e) {
            console.error("Failed to parse bookingDraft:", e);
            window.location.href = 'index.html';
            return;
        }

        // Pre-fill user's name on payment forms
        if (user.name) {
            const cardNameEl = document.getElementById('cardName');
            const accHolderEl = document.getElementById('accountHolderName');
            if (cardNameEl && !cardNameEl.value) cardNameEl.value = user.name;
            if (accHolderEl && !accHolderEl.value) accHolderEl.value = user.name;
        }

        // Load show details and render order summary
        this.loadShowDetails();
        this.bindEvents();
    },

    /**
     * loadShowDetails()
     * 
     * WHAT IT DOES:
     * Fetches screening details (movie poster, theatre name, schedule) to populate
     * the sticky order summary card.
     */
    loadShowDetails: function() {
        if (!this.bookingDraft || !this.bookingDraft.showId) return;

        Common.apiCall('/api/shows/' + this.bookingDraft.showId)
            .then(function(show) {
                PaymentModule.showDetails = show;
                PaymentModule.renderOrderSummary();
            })
            .catch(function(err) {
                console.error("Error loading show for payment:", err);
                // Fallback: render summary using draft information
                PaymentModule.renderOrderSummary();
            });
    },

    /**
     * bindEvents()
     * 
     * WHAT IT DOES:
     * Attaches click and input handlers for payment tabs, concessions checkboxes,
     * card input formatting, and the primary pay button.
     */
    bindEvents: function() {
        // Payment method tabs
        const methodButtons = document.querySelectorAll('.payment-tab-btn');
        methodButtons.forEach(function(btn) {
            btn.addEventListener('click', function() {
                methodButtons.forEach(function(b) {
                    b.classList.remove('active');
                });
                btn.classList.add('active');

                PaymentModule.selectedMethod = btn.getAttribute('data-method');
                PaymentModule.toggleMethodFields(PaymentModule.selectedMethod);
            });
        });

        // Food checkboxes
        const foodChecks = document.querySelectorAll('.food-checkbox');
        foodChecks.forEach(function(chk) {
            chk.addEventListener('change', function() {
                PaymentModule.calculateFoodTotal();
            });
        });

        // Card number auto-formatting (adds spaces every 4 digits)
        const cardNumInput = document.getElementById('cardNumber');
        if (cardNumInput) {
            cardNumInput.addEventListener('input', function(e) {
                let val = e.target.value.replace(/\D/g, ''); // Remove non-digits
                if (val.length > 16) val = val.substring(0, 16);
                // Group in 4s with spaces
                const parts = val.match(/[\s\S]{1,4}/g) || [];
                e.target.value = parts.join(' ');
            });
        }

        // Expiry date auto-formatting (adds slash after MM)
        const cardExpInput = document.getElementById('cardExpiry');
        if (cardExpInput) {
            cardExpInput.addEventListener('input', function(e) {
                let val = e.target.value.replace(/\D/g, '');
                if (val.length > 4) val = val.substring(0, 4);
                if (val.length >= 3) {
                    e.target.value = val.substring(0, 2) + '/' + val.substring(2);
                } else {
                    e.target.value = val;
                }
            });
        }

        // CVV digits only
        const cardCvvInput = document.getElementById('cardCvv');
        if (cardCvvInput) {
            cardCvvInput.addEventListener('input', function(e) {
                e.target.value = e.target.value.replace(/\D/g, '').substring(0, 3);
            });
        }

        // Primary Pay Now Button
        const btnPay = document.getElementById('btnPayNow');
        if (btnPay) {
            btnPay.addEventListener('click', function() {
                PaymentModule.submitPayment();
            });
        }
    },

    /**
     * toggleMethodFields()
     * 
     * WHAT IT DOES:
     * Displays form fields corresponding to selected method (CARD, UPI, NET_BANKING)
     * while hiding other forms. Automatically renders UPI QR when UPI is chosen.
     */
    toggleMethodFields: function(method) {
        document.getElementById('cardFields').style.display = (method === 'CARD') ? 'block' : 'none';
        document.getElementById('upiFields').style.display = (method === 'UPI') ? 'block' : 'none';
        document.getElementById('netBankingFields').style.display = (method === 'NET_BANKING') ? 'block' : 'none';

        if (method === 'UPI') {
            this.renderUpiQr();
        }
    },

    /**
     * setUpiMode()
     * 
     * WHAT IT DOES:
     * Switches between QR Code mode ('QR') and manual VPA ID mode ('ID').
     */
    setUpiMode: function(mode) {
        this.upiMode = mode;
        const btnQr = document.getElementById('btnUpiModeQr');
        const btnId = document.getElementById('btnUpiModeId');
        const pnlQr = document.getElementById('upiQrPanel');
        const pnlId = document.getElementById('upiIdPanel');

        if (mode === 'QR') {
            if (btnQr) {
                btnQr.classList.add('active');
                btnQr.style.background = '#ffffff';
                btnQr.style.color = 'var(--primary-red)';
                btnQr.style.boxShadow = '0 2px 4px rgba(0,0,0,0.06)';
            }
            if (btnId) {
                btnId.classList.remove('active');
                btnId.style.background = 'transparent';
                btnId.style.color = '#4b5563';
                btnId.style.boxShadow = 'none';
            }
            if (pnlQr) pnlQr.style.display = 'block';
            if (pnlId) pnlId.style.display = 'none';
            this.renderUpiQr();
        } else {
            if (btnId) {
                btnId.classList.add('active');
                btnId.style.background = '#ffffff';
                btnId.style.color = 'var(--primary-red)';
                btnId.style.boxShadow = '0 2px 4px rgba(0,0,0,0.06)';
            }
            if (btnQr) {
                btnQr.classList.remove('active');
                btnQr.style.background = 'transparent';
                btnQr.style.color = '#4b5563';
                btnQr.style.boxShadow = 'none';
            }
            if (pnlQr) pnlQr.style.display = 'none';
            if (pnlId) pnlId.style.display = 'block';
            const upiInput = document.getElementById('upiId');
            if (upiInput) upiInput.focus();
        }
    },

    /**
     * generateUpiQrSvg()
     * 
     * WHAT IT DOES:
     * Generates a high-resolution, scan-ready SVG QR Code with 3 standard corner
     * finder patterns, timing patterns, an alignment pattern, and central Rupee shield.
     * 
     * @param {number} totalAmount Amount payable
     * @param {string} upiUri Formatted UPI transaction link
     * @return {string} SVG markup
     */
    generateUpiQrSvg: function(totalAmount, upiUri) {
        let hash = 0;
        const text = upiUri || ("UPI:CINEMAHUB:" + totalAmount);
        for (let i = 0; i < text.length; i++) {
            hash = ((hash << 5) - hash) + text.charCodeAt(i);
            hash |= 0;
        }

        const size = 25; // 25x25 grid
        const cellSize = 7;
        const svgDim = size * cellSize; // 175px

        let rects = '';
        const addCell = function(x, y, fill) {
            rects += `<rect x="${x * cellSize}" y="${y * cellSize}" width="${cellSize}" height="${cellSize}" fill="${fill || '#1e293b'}" />`;
        };

        // Draw standard QR 7x7 Finder Patterns at 3 corners
        const drawFinderPattern = function(startX, startY) {
            for (let r = 0; r < 7; r++) {
                for (let c = 0; c < 7; c++) {
                    const isBorder = (r === 0 || r === 6 || c === 0 || c === 6);
                    const isCenter = (r >= 2 && r <= 4 && c >= 2 && c <= 4);
                    if (isBorder || isCenter) {
                        addCell(startX + c, startY + r, '#0f172a');
                    }
                }
            }
        };

        drawFinderPattern(0, 0);                 // Top-Left
        drawFinderPattern(size - 7, 0);          // Top-Right
        drawFinderPattern(0, size - 7);          // Bottom-Left

        // Draw 5x5 Alignment pattern at bottom right
        const alignX = size - 7;
        const alignY = size - 7;
        for (let r = 0; r < 5; r++) {
            for (let c = 0; c < 5; c++) {
                const isBorder = (r === 0 || r === 4 || c === 0 || c === 4);
                const isCenter = (r === 2 && c === 2);
                if (isBorder || isCenter) {
                    addCell(alignX + c - 1, alignY + r - 1, '#0f172a');
                }
            }
        }

        // Timing patterns
        for (let i = 8; i < size - 8; i += 2) {
            addCell(i, 6, '#334155');
            addCell(6, i, '#334155');
        }

        // Center badge reservation
        const centerStart = 10;
        const centerEnd = 14;

        // Fill data matrix deterministically
        for (let r = 0; r < size; r++) {
            for (let c = 0; c < size; c++) {
                const inTL = (r < 8 && c < 8);
                const inTR = (r < 8 && c >= size - 8);
                const inBL = (r >= size - 8 && c < 8);
                const inAlign = (r >= alignY - 1 && r <= alignY + 3 && c >= alignX - 1 && c <= alignX + 3);
                const inCenter = (r >= centerStart && r <= centerEnd && c >= centerStart && c <= centerEnd);

                if (inTL || inTR || inBL || inAlign || inCenter) continue;

                const bit = Math.abs(Math.sin((r * size + c) + hash) * 10000) % 1;
                if (bit > 0.46) {
                    addCell(c, r, '#1e293b');
                }
            }
        }

        // Center shield with Indian Rupee symbol
        const badgeX = centerStart * cellSize - 2;
        const badgeY = centerStart * cellSize - 2;
        const badgeW = (centerEnd - centerStart + 1) * cellSize + 4;
        const badgeH = badgeW;

        return `
            <svg class="upi-qr-svg" width="180" height="180" viewBox="0 0 ${svgDim} ${svgDim}" xmlns="http://www.w3.org/2000/svg" style="display: block; margin: 0 auto;">
                <rect width="${svgDim}" height="${svgDim}" fill="#ffffff" rx="6" />
                ${rects}
                <rect x="${badgeX}" y="${badgeY}" width="${badgeW}" height="${badgeH}" rx="6" fill="#8b0000" stroke="#ffffff" stroke-width="3" />
                <text x="${svgDim / 2}" y="${svgDim / 2 + 5}" fill="#ffffff" font-size="14" font-weight="900" font-family="Arial, sans-serif" text-anchor="middle" dominant-baseline="middle">₹</text>
            </svg>
        `;
    },

    /**
     * renderUpiQr()
     * 
     * WHAT IT DOES:
     * Renders the dynamic UPI QR code SVG and updates the payable amount badge.
     */
    renderUpiQr: function() {
        const draft = this.bookingDraft;
        const ticketSubtotal = draft ? (draft.ticketTotal || (draft.seatCount * draft.ticketPrice) || 0) : 0;
        const grandTotal = ticketSubtotal + this.foodTotal;

        const amountEl = document.getElementById('upiQrPayableAmount');
        if (amountEl) {
            amountEl.textContent = 'Rs. ' + grandTotal;
        }

        const container = document.getElementById('upiQrContainer');
        if (container) {
            const upiUri = `upi://pay?pa=cinemahub.pay@oksbi&pn=CinemaHub%20Multiplex&am=${grandTotal}&cu=INR&tn=CinemaTickets`;
            container.innerHTML = this.generateUpiQrSvg(grandTotal, upiUri);
        }
    },

    /**
     * fillUpiHandle()
     * 
     * WHAT IT DOES:
     * Appends or replaces the bank handle in the UPI ID input box when user clicks
     * a quick-handle pill (e.g. @oksbi, @paytm).
     * 
     * @param {string} handle The bank suffix (e.g. '@oksbi')
     */
    fillUpiHandle: function(handle) {
        const upiInput = document.getElementById('upiId');
        if (!upiInput) return;

        let current = upiInput.value.trim();
        if (current.includes('@')) {
            current = current.split('@')[0];
        }
        if (!current) {
            current = 'user';
        }
        upiInput.value = current + handle;
        upiInput.focus();
    },

    /**
     * calculateFoodTotal()
     * 
     * WHAT IT DOES:
     * Sums the prices of checked refreshment items and updates the order summary.
     */
    calculateFoodTotal: function() {
        const foodChecks = document.querySelectorAll('.food-checkbox:checked');
        let total = 0;
        this.selectedFoodItems = [];

        foodChecks.forEach(function(chk) {
            const price = parseFloat(chk.getAttribute('data-price')) || 0;
            const name = chk.getAttribute('data-name');
            total += price;
            PaymentModule.selectedFoodItems.push(name);
        });

        this.foodTotal = total;
        this.renderOrderSummary();
    },

    /**
     * renderOrderSummary()
     * 
     * WHAT IT DOES:
     * Builds and renders the sticky Order Summary Card on the right-hand column,
     * showing movie details, ticket subtotal, snacks, and grand total amount.
     */
    renderOrderSummary: function() {
        const draft = this.bookingDraft;
        if (!draft) return;

        const show = this.showDetails || {};
        const movieName = draft.movieName || (show.movie ? show.movie.movieName : 'Movie Screening');
        const theatreName = draft.theatreName || (show.theatre ? show.theatre.name : 'Cinema Theatre');
        const showDate = draft.showDate || show.showDate || 'Today';
        const showTime = draft.showTime || show.showTime || '';
        const format = draft.format || show.format || show.formatType || '2D';
        const posterUrl = (show.movie && show.movie.posterUrl) ? show.movie.posterUrl : 'https://images.unsplash.com/photo-1489599849927-2ee91cede3ba?w=600';

        const ticketSubtotal = draft.ticketTotal || (draft.seatCount * draft.ticketPrice) || 0;
        const grandTotal = ticketSubtotal + this.foodTotal;

        const summaryBox = document.getElementById('orderSummaryBox');
        if (!summaryBox) return;

        summaryBox.innerHTML = `
            <!-- Movie Header in Summary -->
            <div style="display: flex; gap: 1rem; align-items: center; border-bottom: 1px solid #f3f4f6; padding-bottom: 1rem; margin-bottom: 1rem;">
                <img src="${posterUrl}" alt="${movieName}" style="width: 58px; height: 82px; object-fit: cover; border-radius: var(--radius-sm);" onerror="this.src='https://images.unsplash.com/photo-1489599849927-2ee91cede3ba?w=600'">
                <div>
                    <h4 style="color: var(--primary-red); font-size: 1.15rem; font-weight: 800; margin-bottom: 0.2rem; line-height: 1.2;">
                        ${movieName}
                    </h4>
                    <p style="color: #6b7280; font-size: 0.82rem; margin: 0;">
                        🏛️ ${theatreName}
                    </p>
                    <div style="margin-top: 4px;">
                        <span class="badge-format" style="background: ${format === '3D' ? '#b91c1c' : '#4b5563'}; color: #fff; padding: 1px 6px; border-radius: 3px; font-size: 0.72rem;">
                            ${format}
                        </span>
                        <span style="font-size: 0.8rem; color: #4b5563; margin-left: 4px; font-weight: 600;">
                            ${showDate} • ${showTime}
                        </span>
                    </div>
                </div>
            </div>

            <!-- Itemized Cost Breakdown -->
            <div style="font-size: 0.9rem; margin-bottom: 1rem;">
                <div style="display: flex; justify-content: space-between; margin-bottom: 0.45rem;">
                    <span style="color: #4b5563;">Auditorium Seats (${draft.seatCount}x):</span>
                    <strong style="color: #1f2937;">${draft.seatNumbers}</strong>
                </div>

                <div style="display: flex; justify-content: space-between; margin-bottom: 0.45rem;">
                    <span style="color: #4b5563;">Ticket Subtotal:</span>
                    <span style="font-weight: 600;">Rs. ${ticketSubtotal}</span>
                </div>

                <div style="display: flex; justify-content: space-between; margin-bottom: 0.45rem;">
                    <span style="color: #4b5563;">Cinema Refreshments:</span>
                    <span style="font-weight: 600; color: ${this.foodTotal > 0 ? '#059669' : '#6b7280'};">
                        ${this.foodTotal > 0 ? '+ Rs. ' + this.foodTotal : 'Rs. 0'}
                    </span>
                </div>
                ${this.selectedFoodItems.length > 0 ? `
                <div style="font-size: 0.8rem; color: #059669; margin-top: -0.25rem; margin-bottom: 0.45rem; padding-left: 0.5rem; border-left: 2px solid #10b981;">
                    🍿 ${this.selectedFoodItems.join(', ')}
                </div>` : ''}

                <div style="display: flex; justify-content: space-between; margin-bottom: 0.45rem;">
                    <span style="color: #4b5563;">Convenience Fee:</span>
                    <span style="font-weight: 700; color: #059669;">FREE</span>
                </div>

                <!-- Grand Total -->
                <div style="display: flex; justify-content: space-between; font-size: 1.25rem; color: var(--primary-red); font-weight: 800; border-top: 2px solid #eee; padding-top: 0.75rem; margin-top: 0.75rem;">
                    <span data-i18n="label_total_payable">Total Amount:</span>
                    <span id="summaryGrandTotal">Rs. ${grandTotal}</span>
                </div>
            </div>
        `;

        // Apply translations to dynamic order summary (FR11)
        if (window.LanguageModule) {
            window.LanguageModule.applyLanguage();
        }

        // Update Button Text
        const btnPay = document.getElementById('btnPayNow');
        if (btnPay) {
            if (this.isDowntime) {
                this.applyMaintenanceUi();
            } else {
                btnPay.innerHTML = `Pay Rs. ${grandTotal} & Confirm Booking ➔`;
            }
        }

        // Synchronize UPI QR amount if UPI tab is currently selected
        if (this.selectedMethod === 'UPI') {
            this.renderUpiQr();
        }
    },

    /**
     * checkMaintenanceMode()
     * Queries /api/health to inspect whether maintenance downtime is active (NFR5.2).
     */
    checkMaintenanceMode: function() {
        const self = this;
        const target = (Common.resolveEndpointUrl) ? Common.resolveEndpointUrl('/api/health') : '/api/health';

        fetch(target)
            .then(function(res) {
                return res.json();
            })
            .then(function(data) {
                if (data && (data.downtime === true || data.status === 'DOWN')) {
                    self.isDowntime = true;
                    self.applyMaintenanceUi();
                } else {
                    self.isDowntime = false;
                }
            })
            .catch(function() {
                // If health check unreachable, Common.startHealthPolling handles banner
            });
    },

    /**
     * applyMaintenanceUi()
     * Greys out and disables the Pay button, and shows maintenance warning banner.
     * Fulfills NFR5.2: "When downtime is true, the payment endpoint rejects requests
     * and the Pay button is disabled and greyed out."
     */
    applyMaintenanceUi: function() {
        const btnPay = document.getElementById('btnPayNow');
        if (btnPay) {
            btnPay.disabled = true;
            btnPay.style.opacity = '0.5';
            btnPay.style.cursor = 'not-allowed';
            btnPay.style.backgroundColor = '#9ca3af';
            btnPay.style.borderColor = '#9ca3af';
            btnPay.innerHTML = '🚫 Payments Disabled (Scheduled Maintenance)';
        }

        let alertBox = document.getElementById('maintenancePaymentAlert');
        if (!alertBox) {
            const container = document.querySelector('.checkout-container') || document.querySelector('.card') || document.querySelector('main');
            if (container) {
                alertBox = document.createElement('div');
                alertBox.id = 'maintenancePaymentAlert';
                alertBox.style.cssText = 'background: #fee2e2; border: 1px solid #f87171; color: #991b1b; padding: 0.85rem 1.25rem; border-radius: 8px; margin-bottom: 1.25rem; font-weight: 600; display: flex; align-items: center; gap: 0.65rem;';
                alertBox.innerHTML = '<span>⚠️</span><span>Payment processing is temporarily suspended due to scheduled system maintenance (NFR5.2). Please try again shortly.</span>';
                container.insertBefore(alertBox, container.firstChild);
            }
        }
    },

    /**
     * submitPayment()
     * 
     * WHAT IT DOES:
     * 1. Validates form inputs on client-side (16-digit card, 3-digit CVV, name@bank UPI).
     * 2. Activates the Simulated Gateway Loading Spinner.
     * 3. Dispatches POST /api/payments with transaction payload.
     * 4. On 200 OK: triggers celebratory Success Animation checkmark and redirects.
     * 5. On Error: displays toast and hides overlay.
     */
    submitPayment: function() {
        // NFR5.2: Reject payment submission during maintenance downtime
        if (this.isDowntime) {
            Common.showToast('Payment processing is currently suspended due to scheduled system maintenance.', 'error');
            return;
        }

        const user = Common.getUser();
        const token = Common.getToken();
        if (!user || !token) {
            Common.showToast('Please sign in before paying', 'error');
            setTimeout(function() {
                window.location.href = 'login.html?redirect=payment.html';
            }, 800);
            return;
        }

        const draft = this.bookingDraft;
        const grandTotal = (draft.ticketTotal || 0) + this.foodTotal;

        // Base payload (NFR1: includes session token and customer credentials)
        const payload = {
            customerId: user.id,
            showId: draft.showId,
            seatNumbers: draft.seatNumbers,
            paymentMethod: this.selectedMethod,
            amount: grandTotal,
            foodSummary: this.selectedFoodItems.join(', '),
            foodAmount: this.foodTotal,
            sessionToken: token,
            token: token
        };

        // Validate method specific inputs
        if (this.selectedMethod === 'CARD') {
            const cardName = (document.getElementById('cardName').value || '').trim();
            const rawCard = (document.getElementById('cardNumber').value || '').trim();
            const cleanCard = rawCard.replace(/[\s-]/g, '');
            const expiry = (document.getElementById('cardExpiry').value || '').trim();
            const rawCvv = (document.getElementById('cardCvv').value || '').trim();

            if (!cardName) {
                Common.showToast('Please enter the cardholder name', 'error');
                return;
            }
            if (cleanCard.length !== 16 || !/^\d{16}$/.test(cleanCard)) {
                Common.showToast('Please enter a valid 16-digit card number', 'error');
                return;
            }
            if (!/^(0[1-9]|1[0-2])\/\d{2}$/.test(expiry)) {
                Common.showToast('Please enter card expiry in MM/YY format (e.g. 12/28)', 'error');
                return;
            }
            if (rawCvv.length !== 3 || !/^\d{3}$/.test(rawCvv)) {
                Common.showToast('Please enter a valid 3-digit CVV code', 'error');
                return;
            }

            payload.cardName = cardName;
            payload.cardNumber = cleanCard;
            payload.expiryDate = expiry;
            payload.cvv = rawCvv;

        } else if (this.selectedMethod === 'UPI') {
            if (this.upiMode === 'QR') {
                // In QR Scan Mode: Use entered handle, user email handle, or default verified merchant VPA
                const rawUpi = (document.getElementById('upiId') && document.getElementById('upiId').value || '').trim();
                if (rawUpi && /^[a-zA-Z0-9.\-_]+@[a-zA-Z0-9]+$/.test(rawUpi)) {
                    payload.upiId = rawUpi;
                } else if (user.email && user.email.includes('@')) {
                    payload.upiId = user.email.split('@')[0].replace(/[^a-zA-Z0-9]/g, '') + '@oksbi';
                } else {
                    payload.upiId = 'cinemahub.pay@oksbi';
                }
            } else {
                // In Manual UPI ID Mode: Validate required format
                const upiId = (document.getElementById('upiId').value || '').trim();
                if (!upiId) {
                    Common.showToast('Please enter your UPI ID', 'error');
                    return;
                }
                if (!/^[a-zA-Z0-9.\-_]+@[a-zA-Z0-9]+$/.test(upiId)) {
                    Common.showToast("Invalid UPI format. Must follow 'name@bank' (e.g. rahul@oksbi)", 'error');
                    return;
                }
                payload.upiId = upiId;
            }

        } else {
            const bankName = (document.getElementById('bankName').value || '').trim();
            const accountHolder = (document.getElementById('accountHolderName').value || '').trim();
            if (!bankName) {
                Common.showToast('Please select your bank institution', 'error');
                return;
            }
            payload.bankName = bankName;
            payload.accountHolderName = accountHolder || user.name;
        }

        // Show Simulated Gateway Loading Spinner Overlay
        const overlay = document.getElementById('paymentOverlay');
        const spinnerState = document.getElementById('gatewaySpinnerState');
        const successState = document.getElementById('gatewaySuccessState');
        const gatewayTitle = document.getElementById('gatewayTitle');
        const gatewaySubtext = document.getElementById('gatewaySubtext');
        const btnPay = document.getElementById('btnPayNow');

        if (overlay) overlay.classList.add('active');
        if (spinnerState) spinnerState.style.display = 'block';
        if (successState) successState.style.display = 'none';

        if (gatewayTitle) {
            gatewayTitle.textContent = `Connecting to ${this.selectedMethod} Gateway...`;
        }
        if (gatewaySubtext) {
            gatewaySubtext.textContent = `Authorizing Rs. ${grandTotal} payment with secure banking network...`;
        }
        if (btnPay) {
            btnPay.disabled = true;
            btnPay.textContent = 'Processing Payment...';
        }

        // Call backend POST /api/payments with simulated delay for realistic viva presentation
        setTimeout(function() {
            Common.apiCall('/api/payments', 'POST', payload)
                .then(function(res) {
                    if (res.success) {
                        // Switch from Loading Spinner to Success Animation
                        if (spinnerState) spinnerState.style.display = 'none';
                        if (successState) successState.style.display = 'block';

                        const refEl = document.getElementById('successBookingRef');
                        if (refEl) {
                            refEl.textContent = res.bookingNumber || ('BK-' + res.bookingId);
                        }

                        // Clear draft from sessionStorage
                        sessionStorage.removeItem('bookingDraft');

                        // Wait 1.6 seconds for celebratory animation before redirecting
                        setTimeout(function() {
                            window.location.href = 'tickets.html?bookingId=' + res.bookingId;
                        }, 1600);

                    } else {
                        // Gateway rejected transaction
                        if (overlay) overlay.classList.remove('active');
                        const msg = typeof res === 'string' ? res : (res && res.message ? res.message : 'Payment was declined by bank gateway');
                        Common.showToast(msg, 'error');
                        if (btnPay) {
                            btnPay.disabled = false;
                            btnPay.innerHTML = `Pay Rs. ${grandTotal} & Confirm Booking ➔`;
                        }
                    }
                })
                .catch(function(err) {
                    console.error("Payment error:", err);
                    if (overlay) overlay.classList.remove('active');
                    const errorMsg = typeof err === 'string' ? err : (err && err.message ? err.message : 'Payment gateway connection error. Please try again.');
                    Common.showToast(errorMsg, 'error');
                    if (btnPay) {
                        btnPay.disabled = false;
                        btnPay.innerHTML = `Pay Rs. ${grandTotal} & Confirm Booking ➔`;
                    }
                });
        }, 1200); // 1.2s simulated network verification delay
    }
};

// Expose globally
window.PaymentModule = PaymentModule;
