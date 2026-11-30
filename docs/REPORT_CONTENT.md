# CinemaHub: Online Movie Ticket Booking System

**Course:** Fundamentals of Software Development Life Cycle (SDLC)  
**Course Code:** CSC203B | Semester 3 | Academic Year 2026  
**Engineering Discipline:** Computer Science & Engineering  
**Technology Stack:** Java 17, Spring Boot 3.2.5 [1], Spring Data JPA, H2 Database [2], Vanilla HTML5/CSS3/JavaScript (ES6+) [4]  

---

## 1. Title

**Design and Implementation of an Enterprise Multi-Tier Online Movie Ticket Booking System (CinemaHub)**

---

## 2. Problem Statement

Conventional physical cinema box office operations suffer from severe operational bottlenecks: long manual ticketing queues, absence of visual seating transparency, lack of automated ticket delivery, and frequent double-booking conflicts during major blockbuster releases. Furthermore, legacy cinema management platforms often fail to provide mobile responsiveness, multi-lingual accessibility, transparent refund calculations, or fault-tolerant failover architectures [1]. Insecure web platforms risk data leakage by returning plain-text passwords or full credit card numbers in API payloads [5].

To address these challenges, **CinemaHub** was designed and engineered as a lightweight, clean-architecture web application built on Spring Boot [1] and standard MVC design principles. It provides an intuitive, responsive single-stylesheet interface [6] without relying on bulky external UI frameworks, while enforcing strict server-side validation, concurrent thread safety, cryptographic password hashing [5], and automatic high-availability failover.

---

## 3. Objectives

The primary engineering objectives of the CinemaHub project are:

1. **Clean Architectural Layering:** Implement an end-to-end MVC architecture in Java 17 and Spring Boot [1] with strict decoupling between Controller, Service, and Repository layers.
2. **Visual Auditorium & Concurrency Control:** Generate dynamic auditorium seating grids (rows A–J, 1–10) with thread-safe synchronized locking to eliminate double-booking race conditions during high-traffic spikes.
3. **Multi-Channel Simulated Checkout:** Provide polymorphic payment gateway processing (Card, UPI, Net Banking) adhering to PCI-DSS standards by strictly storing only masked card numbers [5].
4. **Transparent Cancellation & Refund Lifecycle:** Automate a 3-tier cancellation policy (>24h: 90%, 2–24h: 50%, <2h: 0%) that immediately frees auditorium seats and records audit refund transactions.
5. **Localization & Usability:** Support multi-lingual UI swapping (English, Hindi, Kannada) and automatic device geolocation [3], while enforcing WCAG AA touch-target standards [6].
6. **Resilience & High Availability:** Implement continuous health check polling, administrative maintenance downtime controls, and seamless client-side port failover to backup servers [1].

---

## 4. Stakeholders

| Stakeholder Role | Primary Responsibilities & Interaction with System |
| :--- | :--- |
| **Moviegoer / Customer** | Browses movie catalogue, selects screening dates and formats (2D/3D), reserves auditorium seats, pre-orders refreshments, completes payments, downloads/prints digital tickets, and cancels bookings. |
| **Multiplex Administrator** | Authenticates via the administrative portal, introduces new movie releases into the catalogue, schedules auditorium screenings across multiplex venues, and manages system maintenance downtime. |
| **System Operator / SRE** | Monitors system health endpoints (`/api/health`), reviews delivery outbox logs (Email/WhatsApp/SMS), oversees memory cache TTL performance, and manages server failover instances [1]. |
| **Academic Evaluators** | Assesses software engineering rigor, adherence to SDLC specifications, UML diagram fidelity, code cleanliness, and automated test suite coverage. |

---

## 5. Functional Requirements

| Requirement ID | Requirement Name | Concise Description |
| :--- | :--- | :--- |
| **FR1** | User Registration | Allows new customers to register accounts with full name, unique email, 10-digit mobile, and SHA-256 hashed password [5]. |
| **FR2** | User Login & Authentication | Authenticates user credentials via SHA-256 hash comparison and issues thread-safe in-memory UUID session tokens. |
| **FR3** | Location Selection | Detects nearby cinemas via W3C Geolocation API [3] and provides manual selection across Bengaluru multiplex areas. |
| **FR4** | Movie Search & Catalogue | Displays currently screening blockbusters with instant 300ms debounced search filtering across titles and genres. |
| **FR5** | Seat Selection & Quota | Allows selecting ticket quotas (1–10), renders interactive rows A–J, and locks seats against double-booking. |
| **FR6** | Show Time Selection | Schedules daily screenings grouped by multiplex venue across morning, matinee, evening, and night slots. |
| **FR7** | Payment Processing | Simulates polymorphic payment authorization via Card, UPI (`name@bank`), and Net Banking with PCI-DSS card masking. |
| **FR8** | 2D & 3D Format Toggle | Filters screenings by 2D and 3D formats with automatic price differential calculation and visual format badges. |
| **FR9** | Multi-Channel Ticket Delivery | Dispatches digital admission passes via Email, WhatsApp, and SMS outbox tables with print-friendly stylesheet output. |
| **FR10** | Ticket Cancellation & Refund | Applies a 3-tier refund policy (>24h: 90%, 2–24h: 50%, <2h: 0%), frees reserved seats, and logs audit refund records. |
| **FR11** | Preferred Language Selection | Dynamically translates UI elements into English, Hindi, and Kannada on the client side using `data-i18n` dictionaries. |
| **FR12** | Ratings & Community Reviews | Enables verified ticket holders to rate movies (1–5 stars) and submit 300-character audience reviews. |

---

## 6. Non-Functional Requirements

| Requirement ID | Quality Attribute | Concise Description |
| :--- | :--- | :--- |
| **NFR1** | Security & Privacy | Excludes `passwordHash` from all API DTO responses, validates session tokens on payment endpoints, and sanitizes HTML against XSS [5]. |
| **NFR2** | Performance & Concurrency | Guarantees seat map generation in < 30 seconds (SLA), implements 60-second in-memory catalogue caching, and serializes seat locks. |
| **NFR3** | 24/7 Availability | Exposes `/api/health` polled every 30 seconds; displays persistent top alert banner whenever backend services are unreachable. |
| **NFR4** | Usability & Responsiveness | Enforces mobile-first responsive CSS Grid/Flexbox layouts across mobile, tablet, and desktop with minimum 44px tap targets [6]. |
| **NFR5** | Fault Tolerance & Maintenance | Provides a backup server profile (port 8081) with client-side failover [1] and allows toggling maintenance downtime via admin controls. |

---

## 7. Implementation Screenshots

*The following numbered checklist identifies the key user interface screens to capture for the report:*

- [ ] **Figure 1: Customer Account Registration (`register.html`) - FR1**  
  *Caption:* Clean registration card featuring real-time client-side validation for 10-digit mobile phone numbers and password complexity, styled in dark-red cinema velvet.
- [ ] **Figure 2: Customer Sign-In & Session Handling (`login.html`) - FR2**  
  *Caption:* Customer login form with academic one-click demo credentials, inline error handling, and redirection to protected booking screens.
- [ ] **Figure 3: Home Page Showcase & Hero Search Bar (`index.html`) - FR4**  
  *Caption:* Responsive movie catalogue showcase featuring hero banner, popular genre quick-filter tags, and 300ms debounced live movie search.
- [ ] **Figure 4: Multiplex Location Selector Modal (`index.html`) - FR3**  
  *Caption:* Location picker modal supporting manual area selection (Koramangala, Indiranagar, Whitefield, Jayanagar) and live GPS geolocation via the W3C Geolocation API [3].
- [ ] **Figure 5: Movie Details, 2D/3D Showtimes & Official Trailer (`movie.html`) - FR4, FR6, FR8**  
  *Caption:* Movie detail view displaying synopsis, YouTube trailer iframe embed, 3-day date selector pills, 2D/3D experience toggles, and showtimes grouped by theatre.
- [ ] **Figure 6: Verified Audience Ratings & Reviews Section (`movie.html`) - FR12**  
  *Caption:* Clickable 5-star rating widget, 300-character counter review textarea, verified attendee badge, and calculated average rating.
- [ ] **Figure 7: Visual Auditorium Seat Map & Quota Picker (`booking.html`) - FR5**  
  *Caption:* Interactive auditorium seating matrix (rows A–J, columns 1–10) with curved screen indicator, 1–10 seat quota picker, and real-time pricing calculation.
- [ ] **Figure 8: Cinema Concessions & Refreshments Panel (`booking.html`) - UML Refreshment Cart**  
  *Caption:* Concessions selection cards (Caramel Popcorn, Nachos, Beverages) allowing pre-orders delivered directly to auditorium seats.
- [ ] **Figure 9: Polymorphic Multi-Method Payment Gateway (`payment.html`) - FR7**  
  *Caption:* Secure checkout screen with method selection tabs for Credit/Debit Card (with PCI-DSS masking notice), UPI VPA, and Net Banking institutions.
- [ ] **Figure 10: Simulated Gateway Processing & Success Animation (`payment.html`) - FR7**  
  *Caption:* Gateway loading spinner overlay transitioning to SVG checkmark animation upon successful simulated transaction authorization.
- [ ] **Figure 11: Digital Admission Boarding Pass with QR Code (`tickets.html`) - FR9**  
  *Caption:* Printable cinema boarding pass ticket stub featuring booking code, showtime, seat numbers, generated QR placeholder, and simulated Email/WhatsApp dispatch buttons.
- [ ] **Figure 12: Ticket Cancellation & 3-Tier Policy Refund Modal (`tickets.html`) - FR10**  
  *Caption:* Confirmation modal calculating exact refund percentages (90%, 50%, or 0%) and cancellation fees before user confirms cancellation.
- [ ] **Figure 13: Administrator Dashboard & Maintenance Downtime Panel (`admin.html`) - UML Admin Actor, NFR5**  
  *Caption:* Operational dashboard displaying catalogue metrics, movie addition form, show scheduler, and system maintenance toggle switch.
- [ ] **Figure 14: Mobile Responsive Viewport (< 640px) & Touch Navigation - NFR4**  
  *Caption:* Vertical card stacking, full-width touch-friendly buttons (minimum 44px tap target height), and responsive header navigation on mobile screens [6].

---

## 8. Key Source Code Snippets

### FR1: SHA-256 Cryptographic Password Hashing
```java
// File: src/main/java/com/moviebooking/service/AuthService.java
public static String hashPassword(String plainPassword) {
    try {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] encodedHash = digest.digest(plainPassword.getBytes(StandardCharsets.UTF_8));
        StringBuilder hexString = new StringBuilder();
        for (byte b : encodedHash) hexString.append(String.format("%02x", b));
        return hexString.toString(); // 64-character hexadecimal hash
    } catch (NoSuchAlgorithmException e) { throw new RuntimeException("SHA-256 not available", e); }
}
```

### FR2: In-Memory UUID Session Token Generation & Tracking
```java
// File: src/main/java/com/moviebooking/service/AuthService.java
// Generates a cryptographically random session token and stores in ConcurrentHashMap
String sessionToken = UUID.randomUUID().toString();
activeSessions.put(sessionToken, customer);
Map<String, Object> result = new HashMap<>();
result.put("customer", customer);
result.put("token", sessionToken); // Saved to browser localStorage by auth.js
return result;
```

### FR3: Browser Geolocation API Cinema Area Discovery
```javascript
// File: src/main/resources/static/js/location.js
navigator.geolocation.getCurrentPosition(function(position) {
    const lat = position.coords.latitude, lng = position.coords.longitude;
    // Discovers nearest Bengaluru multiplex based on coordinates
    const detectedArea = LocationModule.findNearestArea(lat, lng);
    LocationModule.setCurrentLocation(detectedArea);
}, function(error) { LocationModule.showFallbackAreaModal(); });
```

### FR4: Debounced Real-Time Movie Catalogue Search
```javascript
// File: src/main/resources/static/js/movies.js
let searchDebounceTimer = null;
searchInput.addEventListener('input', function() {
    clearTimeout(searchDebounceTimer);
    // 300ms debounce prevents excessive DOM re-renders and network traffic
    searchDebounceTimer = setTimeout(() => {
        MoviesModule.searchMovies(searchInput.value.trim());
    }, 300);
});
```

### FR5: Synchronized Concurrency Lock Preventing Double-Booking
```java
// File: src/main/java/com/moviebooking/service/SeatService.java
synchronized (seatBookingLock) { // Critical section serializes concurrent seat reservations
    Set<String> alreadyBooked = getOccupiedSeatsForShow(showId);
    for (String seat : requestedSeats) {
        if (alreadyBooked.contains(seat.trim().toUpperCase())) {
            throw new IllegalArgumentException("Seat " + seat + " has already been booked by another customer.");
        }
    }
    bookingRepository.save(new Booking(customer, show, seatNumbers, "HELD", now, totalAmount));
}
```

### FR6: Daily Showtime Multiplex Scheduling
```javascript
// File: src/main/resources/static/js/shows.js
// Groups all retrieved shows by theatre name to render multiplex schedules cleanly
const showsByTheatre = shows.reduce((acc, show) => {
    const theatre = show.theatreName || 'Multiplex Screen';
    if (!acc[theatre]) acc[theatre] = [];
    acc[theatre].push(show);
    return acc;
}, {});
```

### FR7: Strict PCI-DSS Credit Card Masking
```java
// File: src/main/java/com/moviebooking/service/PaymentService.java
// Strict Security: Full 16-digit card number and CVV are NEVER persisted
String lastFourDigits = cleanCard.substring(12);
String maskedCardNumber = "************" + lastFourDigits;
String maskedCvv = "***"; // Never stored raw in database
payment = new CardPayment(savedBooking, amount, "SUCCESS", cardName, maskedCardNumber, expiry, maskedCvv);
paymentRepository.save(payment);
```

### FR8: 2D & 3D Experience Format Toggle
```javascript
// File: src/main/resources/static/js/shows.js
// Filters current schedule when customer toggles between All, 2D, and 3D formats
const filtered = allShows.filter(s => {
    if (currentFormatFilter === 'ALL') return true;
    return s.format && s.format.toUpperCase().includes(currentFormatFilter);
});
```

### FR9: Simulated Multi-Channel Ticket Dispatch to Outbox
```java
// File: src/main/java/com/moviebooking/service/TicketDeliveryService.java
// Persists ticket dispatch into database outbox and outputs formatted log
OutboxMessage msg = new OutboxMessage(ticket.getId(), recipient, channel, formattedMessage, "SENT");
outboxRepository.save(msg);
System.out.printf(">>> [OUTBOX %s] To: %s | Seat: %s | Movie: %s%n", channel, recipient, ticket.getSeatNumber(), ticket.getMovieName());
```

### FR10: Three-Tier Cancellation Policy Rate Evaluation
```java
// File: src/main/java/com/moviebooking/service/CancellationService.java
if (diffHours < 2.0) {
    canCancel = false; refundRate = 0.0; // Tier 3: < 2 hours -> strictly non-refundable
} else if (diffHours <= 24.0) {
    canCancel = true; refundRate = 0.50; // Tier 2: 2 to 24 hours -> 50% refund
} else {
    canCancel = true; refundRate = 0.90; // Tier 1: > 24 hours -> 90% refund (10% fee)
}
```

### FR11: Dynamic Client-Side Language Translation
```javascript
// File: src/main/resources/static/js/language.js
document.querySelectorAll('[data-i18n]').forEach(el => {
    const key = el.getAttribute('data-i18n');
    if (translations[currentLang] && translations[currentLang][key]) {
        el.textContent = translations[currentLang][key]; // Instant UI swapping without reload
    }
});
```

### FR12: Movie Average Rating Recalculation
```java
// File: src/main/java/com/moviebooking/service/MovieService.java
List<Review> reviews = reviewRepository.findByMovieId(movieId);
double average = reviews.stream().mapToInt(Review::getRating).average().orElse(0.0);
movie.setRating(Math.round(average * 10.0) / 10.0); // Persist updated 1-5 score
movieRepository.save(movie);
```

### NFR1: Prevention of User Data Leakage in API Payloads
```java
// File: src/main/java/com/moviebooking/controller/CustomerController.java
// Converts Customer entity into safe map, intentionally omitting passwordHash
Map<String, Object> safe = new HashMap<>();
safe.put("id", c.getId()); safe.put("name", c.getName());
safe.put("email", c.getEmail()); safe.put("phoneNumber", c.getPhoneNumber());
return safe; // passwordHash is NEVER exposed over the network
```

### NFR2: High-Traffic In-Memory Caching (60s Expiry)
```java
// File: src/main/java/com/moviebooking/service/MovieService.java
if (cachedMovies != null && (System.currentTimeMillis() - cacheTimestamp < 60000L)) {
    return cachedMovies; // Cache Hit: Avoids database hit during traffic spikes
}
List<Movie> fresh = movieRepository.findAll();
cachedMovies = fresh; cacheTimestamp = System.currentTimeMillis();
return fresh;
```

### NFR3: Health Check Polling with Error Banner Display
```javascript
// File: src/main/resources/static/js/common.js
fetch('/api/health').then(res => {
    if (!res.ok) throw new Error();
    document.getElementById('healthWarningBanner').style.display = 'none';
}).catch(() => {
    // Unreachable: Display persistent red alert banner to user
    document.getElementById('healthWarningBanner').style.display = 'block';
});
```

### NFR4: Responsive Grid Layout & Touch-Friendly CSS
```css
/* File: src/main/resources/static/css/style.css */
.seat-count-btn, .btn-red, .btn-outline {
    min-width: 44px; min-height: 44px; /* WCAG 2.1 touch tap-target standard */
}
@media (max-width: 640px) {
    .movie-grid, .checkout-layout-grid { grid-template-columns: 1fr; }
    .cinema-ticket-pass { flex-direction: column; }
}
```

### NFR5: Maintenance Mode Rejection of Payments
```java
// File: src/main/java/com/moviebooking/service/PaymentService.java
if (maintenanceService.isDowntime()) {
    // Rejects payment execution with HTTP 503 during scheduled maintenance
    throw new IllegalStateException("Payment processing is currently suspended due to scheduled system maintenance.");
}
```

---

## 9. Test Cases with Test Results

*Below is the condensed system test report (15 most critical tests) verified via automated JUnit 5 execution (`BUILD SUCCESS` - 26/26 tests passed).*

| Test ID | Requirement | Test Description | Input Data | Expected Result | Actual Result | Status |
| :--- | :--- | :--- | :--- | :--- | :--- | :---: |
| **TC-01** | **FR1** (Reg) | Register customer with valid details | Name: `"Ananya"`, Email: `"ananya@test.com"`, Phone: `"9876543210"`, Pass: `"secret123"` | Customer created, ID assigned, password hashed via SHA-256 (`64-char hex`) [5] | Customer saved, password encrypted, redirected to `login.html` | **PASS** |
| **TC-02** | **FR1** (Reg) | Register customer with existing email | Email: `"aastha@example.com"` (already registered) | Registration rejected: `"An account with email ... already exists"` | Rejected with HTTP 400 & inline alert: `"already exists! Please log in"` | **PASS** |
| **TC-03** | **FR2** (Login) | Login with correct email and password | Email: `"aastha@example.com"`, Password: `"password123"` | Login approved, returns UUID session token, saves user in `localStorage` | Login approved, token issued, header shows `"Hi, Aastha Rajput"` | **PASS** |
| **TC-04** | **FR2** (Login) | Login with incorrect password | Email: `"aastha@example.com"`, Password: `"wrongPass999"` | Login rejected with error: `"Invalid email or password"` | Rejected with HTTP 400: `"Invalid email or password. Please check credentials"` | **PASS** |
| **TC-05** | **FR4** (Search) | Search movies by genre or title keyword | Search input: `"Action"` | Returns matching movies (Kantara, Gladiator II, Dune) with ratings | 3 Action movies rendered with titles, genres, and active "Book Now" buttons | **PASS** |
| **TC-06** | **FR5** (Seats) | Select seat quota and pick vacant seats | Quota: `2 Seats`, Picked: `["E1", "E2"]` | Seats turn green, summary computes total payable, button enabled | Seats marked "HELD", order summary shows `Rs. 500`, proceeds to checkout | **PASS** |
| **TC-07** | **FR5** (Seats) | Double-booking prevention race condition | User B attempts to reserve seat `A3` (already booked by User A) | Selection blocked: `"Seat A3 has already been booked by another customer"` | Synchronized lock blocks request with HTTP 409/400; inventory intact | **PASS** |
| **TC-08** | **FR6** (Shows) | Retrieve showtimes for movie and date | Movie ID: `1` (Kantara), Date: Today | Returns schedule grouped by theatre (`10:00 AM`, `01:30 PM`, `07:30 PM`) | Shows grouped cleanly under theatre headers with clickable showtime pills | **PASS** |
| **TC-09** | **FR7** (Pay) | Card payment with 16 digits, 3-digit CVV, MM/YY | Card: `4532 8901 2345 6789`, CVV: `123`, Expiry: `12/28`, Amount: `500.0` | Gateway SUCCESS, booking CONFIRMED, card masked as `************6789` | Gateway marks SUCCESS, booking CONFIRMED, masked card stored, ticket issued | **PASS** |
| **TC-10** | **FR7** (Pay) | Card payment with invalid 15-digit number | Card: `1234 5678 9012 345` (15 digits) | Payment rejected: `"Card number must contain exactly 16 numeric digits"` | Throws `IllegalArgumentException`: `"Card number must contain 16 numeric digits"` | **PASS** |
| **TC-11** | **FR9** (Ticket) | Send admission pass via Email/WhatsApp | Channel: `"EMAIL"`, Recipient: `"aastha@example.com"` | Formatted ticket pass logged to console, outbox table record persisted | Formatted pass printed to console, saved in `outbox`, toast notification shown | **PASS** |
| **TC-12** | **FR10** (Cancel) | Cancel ticket > 24 hours before show (Tier 1) | Show: 3 days in future, Paid: `Rs. 500` | 90% refund (`Rs. 450`), 10% fee (`Rs. 50`), seats freed, status CANCELLED | Status marked CANCELLED, `Rs. 450` refund saved in `refunds` table, seats freed | **PASS** |
| **TC-13** | **FR10** (Cancel) | Cancel ticket < 2 hours before show (Tier 3) | Show: 30 minutes in future | Cancellation strictly refused: `"Cancellation is not permitted within 2 hours"` | Blocked: modal shows 0% refund, backend rejects with `IllegalArgumentException` | **PASS** |
| **TC-14** | **NFR1** (Security) | User data leak prevention | Query `GET /api/customers` or `/api/auth/login` | `passwordHash` is NEVER included in any API response (DTO / safe map) | JSON contains `id`, `name`, `email`, `phone`; `passwordHash` is excluded | **PASS** |
| **TC-15** | **NFR5** (Downtime) | Scheduled maintenance downtime enforcement | Admin toggles downtime `true`, customer clicks Pay | Payment rejected with HTTP 503; frontend Pay button disabled & greyed out | Payment rejected: `"Payment processing is currently suspended"`, button greyed out | **PASS** |

---

## 10. Conclusion

### What Works
The CinemaHub system successfully fulfills all 12 Functional Requirements and 5 Non-Functional Requirements. Key achievements include:
- A clean, cohesive MVC architecture combining Spring Boot [1] REST controllers with dynamic vanilla JavaScript frontends.
- Reliable thread-safe auditorium seat booking that eliminates double-booking race conditions under high traffic spikes.
- A simulated polymorphic payment subsystem enforcing strict PCI-DSS masking.
- Multi-lingual dynamic localization (English, Hindi, Kannada) and responsive design adhering to WCAG 2.1 tap-target guidelines [6].
- Automated unit and integration testing via JUnit 5, ensuring robust error handling for boundary cases.

### Project Limitations
1. **Simulated Payment Gateway:** While payment credentials (16-digit cards, 3-digit CVVs, `name@bank` UPI IDs) are rigorously validated, transactions are simulated in software rather than connecting to live banking merchant APIs (e.g., Razorpay, Stripe).
2. **Simulated Ticket Delivery Dispatch:** Digital tickets are logged to an internal `outbox` database table and formatted in the console rather than dispatching real emails or SMS messages via external SMTP/Twilio gateways.
3. **In-Memory Database Persistence:** By default, CinemaHub runs on an in-memory H2 database (`jdbc:h2:mem:moviebookingdb`) [2], meaning data resets upon process termination.

### Future Scope
- **Production Database Migration:** Migrate persistence to enterprise PostgreSQL or MySQL with Flyway database migration scripts.
- **WebSocket Real-Time Seat Synchronization:** Implement STOMP/WebSocket protocols to reflect real-time seat locks instantly across all connected browser clients.
- **Third-Party Payment & SMS Gateways:** Integrate production webhooks for Razorpay/Stripe and Twilio WhatsApp Business APIs.
- **QR Code Turnstile Scanner Integration:** Equip cinema gatekeepers with a dedicated scanner PWA to validate ticket hashes and mark admission turnstile entries.

---

## 11. References

[1] **Spring Boot Documentation Team**, *"Spring Boot Reference Guide: Building Web Applications and Automated Testing"*, VMware Tanzu, 2024. [Online]. Available: https://docs.spring.io/spring-boot/docs/current/reference/html/

[2] **H2 Database Engine Group**, *"H2 Database Architecture and In-Memory SQL Reference"*, Version 2.2, 2024. [Online]. Available: http://www.h2database.com/html/main.html

[3] **Mozilla Developer Network (MDN)**, *"Geolocation API: Using the W3C Geolocation Standard in Modern Web Applications"*, MDN Web Docs, 2024. [Online]. Available: https://developer.mozilla.org/en-US/docs/Web/API/Geolocation_API

[4] **Mozilla Developer Network (MDN)**, *"Fetch API & Asynchronous HTTP Communication in ES6 JavaScript"*, MDN Web Docs, 2024. [Online]. Available: https://developer.mozilla.org/en-US/docs/Web/API/Fetch_API

[5] **Open Web Application Security Project (OWASP)**, *"Password Storage Cheat Sheet & Cryptographic Hashing Standards"*, OWASP Foundation, 2024. [Online]. Available: https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html

[6] **World Wide Web Consortium (W3C)**, *"Web Content Accessibility Guidelines (WCAG) 2.1: Success Criterion 2.5.5 - Target Size"*, W3C Recommendation, 2023. [Online]. Available: https://www.w3.org/WAI/WCAG21/Understanding/target-size.html
