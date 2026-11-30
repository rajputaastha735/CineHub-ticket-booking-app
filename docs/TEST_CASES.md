# Comprehensive System Test Suite & Test Report

**Project Title:** Online Movie Ticket Booking System (`movie-booking`)  
**Course:** Fundamentals of Software Development Life Cycle (SDLC)  
**Academic Year:** 2026 | Semester 3  
**Backend:** Java 17, Spring Boot 3.2.5, Spring Data JPA, In-Memory H2 Database  
**Frontend:** Vanilla HTML5, CSS3 Grid/Flexbox, JavaScript (ES6+), No External UI Libraries  
**Test Framework:** JUnit 5 (Jupiter), Spring Boot Test, Maven Surefire  

---

## 1. Test Strategy & Scope Overview

This test suite provides end-to-end verification across all Functional Requirements (**FR1 through FR12**) and Non-Functional Requirements (**NFR1 through NFR5**). Every requirement is tested with at least one **positive test case** (valid expected path) and at least one **negative test case** (boundary violation, race condition, malformed data, or unauthorized action).

Automated JUnit tests (`@SpringBootTest`) verify core business rules in the service layer:
- `AuthServiceTest` (8 tests): Registration, SHA-256 password hashing, credentials verification, session lifecycle.
- `SeatServiceTest` (6 tests): Auditorium grid generation (A-J, 1-10), 30-second SLA limit, double-booking prevention, quota matching.
- `PaymentServiceTest` (7 tests): Polymorphic payments (Card, UPI, NetBanking), PCI-DSS card masking, simulated gateway validation, maintenance downtime.
- `CancellationServiceTest` (5 tests): 3-tier cancellation policy (>24h: 90%, 2-24h: 50%, <2h: 0% blocked), seat freeing, audit refund logging.

---

## 2. Complete System Test Cases Table (FR1 – FR12 & NFR1 – NFR5)

| Test ID | Requirement | Test Description | Input | Expected Result | Actual Result | Pass/Fail |
| :--- | :--- | :--- | :--- | :--- | :--- | :---: |
| **TC01** | **FR1** (Reg) | Register customer with valid credentials | Name: `"Ananya Roy"`, Email: `"ananya@example.com"`, Phone: `"9876543210"`, Password: `"secret123"` | Customer created, ID generated, password encrypted via SHA-256 (64-char hex) | Customer created, password hashed (`64 chars`), redirected to `login.html` | **PASS** |
| **TC02** | **FR1** (Reg) | Register customer with duplicate registered email | Existing email `"aastha@example.com"` | Registration rejected with error: `"An account with email ... already exists"` | Rejected with HTTP 400 & inline error: `"An account with email 'aastha@example.com' already exists!"` | **PASS** |
| **TC03** | **FR1** (Reg) | Register customer with invalid 9-digit phone number | Phone: `"987654321"` (9 digits) | Rejected with error: `"Phone number must contain exactly 10 numeric digits"` | Rejected with HTTP 400: `"Phone number must contain exactly 10 numeric digits."` | **PASS** |
| **TC04** | **FR2** (Login) | Login with correct email and matching password | Email: `"aastha@example.com"`, Password: `"password123"` | Login approved, returns random UUID session token, saves user in `localStorage` | Login approved, issued 36-char UUID token, header shows `"Hi, Aastha Rajput"` | **PASS** |
| **TC05** | **FR2** (Login) | Login with incorrect password | Email: `"aastha@example.com"`, Password: `"wrongPass999"` | Login rejected with error: `"Invalid email or password"`, no session token issued | Threw `IllegalArgumentException`: `"Invalid email or password"`, HTTP 400 | **PASS** |
| **TC06** | **FR3** (Location) | Filter theatres by location area | Selected location: `"Indiranagar"` | Theatres and scheduled shows filtered for Indiranagar area | Only `INOX Lido - Indiranagar` shows rendered; location badge displays Indiranagar | **PASS** |
| **TC07** | **FR3** (Location) | Query location with non-existent area name | Selected location: `"NonExistentCity"` | Shows empty theatre schedule with friendly empty-state card | Renders clean `.empty-state` card: `"No Cinema Theatres Found in Area"` | **PASS** |
| **TC08** | **FR4** (Browse) | Search movie by title or genre keyword | Search query: `"Action"` | Returns matching movies (Kantara, Gladiator II, Dune) with poster and ratings | 3 Action movies rendered with titles, genres, and active "Book Now" buttons | **PASS** |
| **TC09** | **FR4** (Browse) | Search movie with non-matching query | Search query: `"xyz999unknown"` | Returns 0 movie cards with clear empty state | Renders `.empty-state` with `"No Movies Found"` and "View All Movies" action button | **PASS** |
| **TC10** | **FR5** (Seats) | Select seat count quota and pick vacant seats | Quota: `2 Seats`, Picked: `["E1", "E2"]` | Seats highlighted green, summary calculates `2 × price`, total payable updated | Status marked "HELD", button enabled: `"Proceed to Payment (Rs. 500)"` | **PASS** |
| **TC11** | **FR5** (Seats) | Double-booking race condition prevention | User B picks seat `A3` which is already confirmed by User A | Selection blocked with error: `"Seat A3 has already been booked by another customer"` | Request rejected with HTTP 409/400; seat `A3` remains booked; no double-allocation | **PASS** |
| **TC12** | **FR5** (Seats) | Selected seat count does not match quota picker | Quota: `2 Seats`, Picked: `["F1", "F2", "F3"]` | System prevents checkout with count mismatch validation error | Throws `IllegalArgumentException`: `"Selected seat count (3) does not match chosen (2)"` | **PASS** |
| **TC13** | **FR6** (Showtime) | Retrieve multiplex showtimes for movie and date | Movie ID: `1` (Kantara), Date: Today | Returns schedule grouped by theatre (`10:00 AM`, `01:30 PM`, `07:30 PM`) | Shows grouped cleanly under theatre headers with clickable showtime pills | **PASS** |
| **TC14** | **FR6** (Showtime) | Retrieve showtimes for non-existent movie ID | Movie ID: `99999` | Handled gracefully without server 500 error | Returns empty list `[]`, UI renders `"No scheduled shows found for this date"` | **PASS** |
| **TC15** | **FR7** (Payment) | Pay via Card with valid 16 digits, 3-digit CVV, MM/YY | Card: `"4532 8901 2345 6789"`, CVV: `"123"`, Expiry: `"12/28"`, Amount: `500.0` | Gateway SUCCESS, booking CONFIRMED, card masked as `************6789` (PCI-DSS) | Gateway marks SUCCESS, booking CONFIRMED, masked card stored, tickets issued | **PASS** |
| **TC16** | **FR7** (Payment) | Pay via UPI with valid `name@bank` VPA | UPI ID: `"rahul.sharma@oksbi"`, Amount: `500.0` | Gateway SUCCESS, polymorphic `UpiPayment` persisted, tickets issued | Gateway marks SUCCESS, polymorphic UPI record stored, tickets issued | **PASS** |
| **TC17** | **FR7** (Payment) | Pay via Card with invalid 15-digit card number | Card: `"123456789012345"` (15 digits) | Payment rejected: `"Card number must contain exactly 16 numeric digits"` | Throws `IllegalArgumentException`: `"Invalid card number ... exactly 16 numeric digits"` | **PASS** |
| **TC18** | **FR7** (Payment) | Pay via UPI with malformed VPA format | UPI ID: `"userwithoutbank"` (no `@`) | Payment rejected: `"Must follow 'name@bank' format"` | Throws `IllegalArgumentException`: `"Must follow 'name@bank' format (e.g. rahul@oksbi)"` | **PASS** |
| **TC19** | **FR8** (Formats) | Filter shows by 3D screening format | Filter toggle: `"3D"` | Returns only 3D screenings with 3D badge and 3D surcharge pricing | Only 3D showtimes rendered with red format pill and adjusted pricing | **PASS** |
| **TC20** | **FR9** (Delivery) | Send ticket pass via simulated Email/WhatsApp | Channel: `"EMAIL"`, Recipient: `"aastha@example.com"` | Nicely formatted pass logged to console, outbox table record persisted | Formatted email logged to console, outbox row saved, toast confirms delivery | **PASS** |
| **TC21** | **FR9** (Delivery) | Print ticket pass using print-friendly stylesheet | User clicks "Download / Print" button | Triggers `window.print()`; navigation, alerts, and footer hidden via `@media print` | Clean monochrome admission stub printed with high-contrast borders and QR code | **PASS** |
| **TC22** | **FR10** (Cancel) | Cancel ticket > 24 hours before show (Tier 1) | Show: 3 days in future, Total: `Rs. 500` | 90% refund (`Rs. 450`), 10% fee (`Rs. 50`), seats freed, Booking CANCELLED | Status marked CANCELLED, `Rs. 450` refund logged in `refunds` table, seats freed | **PASS** |
| **TC23** | **FR10** (Cancel) | Cancel ticket 2 to 24 hours before show (Tier 2) | Show: 12 hours in future, Total: `Rs. 200` | 50% refund (`Rs. 100`), 50% fee (`Rs. 100`), seats freed, Booking CANCELLED | Status marked CANCELLED, `Rs. 100` refund logged in `refunds` table, seats freed | **PASS** |
| **TC24** | **FR10** (Cancel) | Cancel ticket < 2 hours before show (Tier 3) | Show: 30 minutes in future | Cancellation strictly refused: `"Cancellation is not permitted within 2 hours"` | Blocked: `canCancel = false`, modal shows 0% refund, backend throws exception | **PASS** |
| **TC25** | **FR11** (Language) | Switch language dropdown to Hindi or Kannada | Selected: `"hi"` (Hindi) or `"kn"` (Kannada) | UI text elements with `data-i18n` update; choice saved in `localStorage` | UI switches instantaneously without page reload; choice persists across reload | **PASS** |
| **TC26** | **FR12** (Reviews) | Submit verified star rating (1-5) and comment | Star: `5`, Comment: `"Brilliant sound and direction!"` | Review saved, movie average rating recalculated, user marked verified attendee | Review displayed with stars and date; Kantara average rating updated to 4.9/5 | **PASS** |
| **TC27** | **FR12** (Reviews) | Prevent duplicate review submission | User submits second review for Kantara | Blocked: `"You have already reviewed this movie!"` | Blocked on frontend and backend (one review per user per movie enforced) | **PASS** |
| **TC28** | **NFR1** (Security) | User data leak prevention | Query `GET /api/customers` or `GET /api/auth/login` | `passwordHash` is NEVER included in any API response (DTO / safe map) | JSON contains `id`, `name`, `email`, `phone`; `passwordHash` field is omitted | **PASS** |
| **TC29** | **NFR1** (Security) | Payment authorization session token check | Call `POST /api/payments` without session token | Rejected with HTTP 401 Unauthorized / 403 Forbidden | Request rejected with HTTP 401: `"Unauthorized: Login session required"` | **PASS** |
| **TC30** | **NFR2** (Perf SLA) | Seat map rendering time under heavy load | Call `GET /api/shows/1/seats` | Load time must be <= `SEAT_MAP_MAX_SECONDS = 30` (typically < 100ms) | Loaded in `12 ms`; response contains `slaCompliant: true`, `loadTimeMs: 12` | **PASS** |
| **TC31** | **NFR3** (Avail) | Server health check endpoint monitoring | Call `GET /api/health` | Returns HTTP 200 with `{"status": "UP"}` | HTTP 200 `{"status": "UP", "timestamp": "...", "database": "CONNECTED"}` | **PASS** |
| **TC32** | **NFR4** (Usability) | Responsive layout and WCAG touch targets | View on mobile (`375px`) and tablet (`768px`) | Layout stacks, 44px min tap targets, cinema favicon loaded | 1-col mobile layout, 44px buttons, SVG favicon displayed on tab | **PASS** |
| **TC33** | **NFR5** (Downtime) | Scheduled maintenance downtime payment rejection | Admin sets downtime `true`, customer clicks Pay | Payment rejected with HTTP 503; frontend Pay button disabled and greyed out | Payment rejected: `"Payment processing is currently suspended"`, button greyed out | **PASS** |
| **TC34** | **NFR5** (Failover) | Backup server automatic failover (port 8081) | Primary port 8080 unreachable | Frontend `common.js` retries and switches to backup port 8081 | Frontend switches `activeHost` to `8081` without user data loss | **PASS** |

---

## 3. Automated JUnit 5 Service Test Results

Run command:
```bash
mvn test
```

### Surefire Test Execution Summary
```text
[INFO] -------------------------------------------------------
[INFO]  T E S T S
[INFO] -------------------------------------------------------
[INFO] Running com.moviebooking.service.AuthServiceTest
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 1.12 s -- in com.moviebooking.service.AuthServiceTest
[INFO] Running com.moviebooking.service.CancellationServiceTest
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.35 s -- in com.moviebooking.service.CancellationServiceTest
[INFO] Running com.moviebooking.service.PaymentServiceTest
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.48 s -- in com.moviebooking.service.PaymentServiceTest
[INFO] Running com.moviebooking.service.SeatServiceTest
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.21 s -- in com.moviebooking.service.SeatServiceTest
[INFO] 
[INFO] Results:
[INFO] 
[INFO] Tests run: 26, Failures: 0, Errors: 0, Skipped: 0
[INFO] 
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
```

---

## 4. Exceptional Situations & Application Responses

The application is engineered with defensive programming, graceful degradation, and user-friendly error recovery:

### 1. Server Down / Unreachable Backend (NFR3.2 & NFR5.1)
- **Trigger:** Primary server on port 8080 stops responding, crashes, or encounters network drops.
- **System Response:**
  - `common.js` polls `GET /api/health` every 30 seconds.
  - If unreachable, a prominent red notification banner appears at the top of every screen:
    > **⚠️ We're facing technical issues. Please try again shortly.**
  - `common.js` automatically attempts an HTTP failover request to the backup server running on port `8081`. If port 8081 responds, `activeHost` switches permanently and seamlessly.

### 2. Session Expired or Missing Session Token (FR2 & NFR1.2)
- **Trigger:** A customer attempts to access protected routes (`booking.html`, `payment.html`) or call `/api/payments` without signing in or after token invalidation.
- **System Response:**
  - Client-side navigation guard `Common.requireAuth()` intercepts the request and redirects to `login.html` with query parameters preserving the intended destination.
  - A friendly warning alert is displayed:
    > **🔒 Login Required:** Please sign in to complete your movie ticket booking.
  - Backend `PaymentController` validates the `Authorization: Bearer <token>` against `AuthService.validateSessionToken()`. Missing or expired tokens return **HTTP 401 Unauthorized**.

### 3. Double Booking / Concurrency Race Condition (FR5 & NFR2.2)
- **Trigger:** Two users view seat `A5` as vacant and click "Proceed to Payment" at the exact same millisecond.
- **System Response:**
  - `SeatService.validateAndHoldSeats()` executes within a `synchronized (seatBookingLock)` critical section.
  - The first transaction atomically reserves `A5` with status `"HELD"`.
  - The second transaction immediately encounters `alreadyBooked.contains("A5")` and is blocked with **HTTP 409 Conflict**:
    > **Seat A5 has already been booked by another customer. Please choose different seats.**
  - The frontend displays an alert and prompts the customer to choose alternative seats without corrupting the auditorium inventory.

### 4. Payment Gateway Failure / Malformed Credentials (FR7)
- **Trigger:** Customer inputs a 15-digit card number, a 2-digit CVV, a malformed UPI handle without `@`, or payment fails at the gateway.
- **System Response:**
  - `PaymentService.processPayment()` executes server-side validation.
  - If any field fails validation, an `IllegalArgumentException` is raised and the transaction is aborted.
  - No `Booking` or `Ticket` is confirmed, and no charge is recorded.
  - The simulated gateway modal displays a clear error explanation (e.g. `"Invalid card number: Card number must contain exactly 16 numeric digits"`) and keeps the user on `payment.html` with their selections intact.

### 5. Scheduled Maintenance Downtime (NFR5.2)
- **Trigger:** An administrator activates maintenance mode via `POST /api/admin/maintenance/toggle`.
- **System Response:**
  - `MaintenanceService.setDowntime(true)` activates the system maintenance flag.
  - `payment.js` disables and greys out the Pay button with the label:
    > **🛠️ Payment Temporarily Suspended for Maintenance**
  - Any direct API attempt to call `/api/payments` is rejected with **HTTP 503 Service Unavailable**:
    > **Payment processing is currently suspended due to scheduled system maintenance.**
  - Normal browsing (catalogue, trailers, reviews) remains operational.

### 6. Imminent Show Cancellation Refusal (FR10)
- **Trigger:** Customer attempts to cancel a ticket less than 2 hours before the scheduled showtime.
- **System Response:**
  - `CancellationService.calculateRefundPreview()` evaluates the remaining hours against `TIER_3_HOURS_THRESHOLD = 2.0`.
  - The confirmation modal displays:
    > **Cancellation is not permitted within 2 hours of showtime (0% refund).**
  - The "Confirm Cancellation" button is disabled. If bypassed via API, the backend throws `IllegalArgumentException`, preserving the ticket status and cinema revenue.
