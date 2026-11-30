# Online Movie Ticket Booking System (`movie-booking`)

A full-stack, beginner-friendly online cinema ticket booking application built for the **Fundamentals of Software Development Life Cycle (SDLC) - CSC203B** academic assignment.

---

## 🛠️ Technology Stack

* **Backend:** Java 17, Spring Boot 3.2.5 (Maven)
* **Persistence:** Spring Data JPA, Hibernate ORM
* **Database:** H2 In-Memory Relational Database (zero configuration, runs in RAM)
* **Frontend:** Plain HTML5, CSS3 (Modern Dark-Red & White Cinema Theme), Vanilla JavaScript (No frameworks, No npm)
* **Architecture:** 3-Tier Layered Architecture (`model` -> `repository` -> `service` -> `controller` -> `static`)

---

## 📂 Project Structure

```
c:\COLLEGE\Sem 3\Fundamentals of SDLC\Cinema ticket booking (SDF)\
│
├── pom.xml                                      # Maven build file (Spring Boot, JPA, H2)
├── run.bat                                      # One-click Windows runner script
├── README.md                                    # Project documentation & viva guide
│
├── src\main\resources\
│   ├── application.properties                   # H2 database & server port 8080 settings
│   └── static\
│       ├── index.html                           # Home page & movie showcase
│       ├── movie.html                           # Movie details, trailer player & reviews
│       ├── booking.html                         # Theatre schedule & interactive seat map
│       ├── payment.html                         # Checkout with Card, UPI, NetBanking & snacks
│       ├── tickets.html                         # Confirmed tickets, print, WhatsApp, cancellation
│       ├── login.html                           # Customer login form
│       ├── register.html                        # New user registration form
│       │
│       ├── css\
│       │   └── style.css                        # Dark-red (#8B0000) & white cinema theme
│       │
│       └── js\
│           ├── common.js                        # Shared fetch API, localStorage, toasts, header/footer
│           ├── auth.js                          # FR1 (Registration) & FR2 (Login/Logout)
│           ├── location.js                      # FR3 (City dropdown & live GPS location)
│           ├── movies.js                        # FR4 (Movie Search & Browse) & FR8 (2D/3D)
│           ├── shows.js                         # FR6 (Show Time & Theatre Selection)
│           ├── seats.js                         # FR5 (Seat Map & Count Selection)
│           ├── payment.js                       # FR7 (Payment Processing: Card, UPI, NetBanking)
│           ├── tickets.js                       # FR9 (Ticket Delivery/Notification) & FR10 (Cancellation & Refund)
│           ├── language.js                      # FR11 (Language Selection Filter)
│           └── reviews.js                       # FR12 (Movie Ratings & Customer Reviews)
│
└── src\main\java\com\moviebooking\
    ├── MovieBookingApplication.java             # Main application entry point
    │
    ├── config\
    │   └── DataLoader.java                      # Seed data for movies, theatres, shows, snacks, reviews
    │
    ├── model\                                   # UML Domain Entities (Plain Getters/Setters)
    │   ├── Customer.java                        # User account with registration() and login()
    │   ├── Theatre.java                         # Cinema hall with location and screening()
    │   ├── Movie.java                           # Film data with displayTrailer()
    │   ├── Show.java                            # Screening schedule with bookSeats() & releaseSeats()
    │   ├── Booking.java                         # Ticket reservation record
    │   ├── Ticket.java                          # Individual admission pass with entry()
    │   ├── Payment.java                         # Base payment entity with confirmation()
    │   │   ├── CardPayment.java                 # Subclass for Credit/Debit cards
    │   │   ├── UpiPayment.java                  # Subclass for UPI VPA payments
    │   │   └── NetBankingPayment.java           # Subclass for Internet banking
    │   ├── Product.java                         # Food & beverage concessions with displayFoodItem()
    │   ├── RefreshmentCart.java                 # Snack cart with addItems() and deleteItems()
    │   └── Review.java                          # User ratings (1-5 stars) and comments
    │
    ├── repository\                              # Spring Data JPA Repositories
    │   ├── CustomerRepository.java
    │   ├── TheatreRepository.java
    │   ├── MovieRepository.java
    │   ├── ShowRepository.java
    │   ├── BookingRepository.java
    │   ├── TicketRepository.java
    │   ├── PaymentRepository.java
    │   ├── ProductRepository.java
    │   ├── RefreshmentCartRepository.java
    │   └── ReviewRepository.java
    │
    ├── service\                                 # Business Logic Layer (One Feature = One Service)
    │   ├── CustomerService.java
    │   ├── LocationService.java
    │   ├── MovieService.java
    │   ├── ShowService.java
    │   ├── SeatService.java
    │   ├── PaymentService.java
    │   ├── TicketService.java
    │   ├── LanguageService.java
    │   └── ReviewService.java
    │
    └── controller\                              # REST APIs (One Feature = One Controller)
        ├── CustomerController.java              # /api/customers
        ├── LocationController.java              # /api/locations
        ├── MovieController.java                 # /api/movies
        ├── ShowController.java                  # /api/shows
        ├── SeatController.java                  # /api/seats
        ├── PaymentController.java               # /api/payments
        ├── TicketController.java                # /api/tickets
        ├── LanguageController.java              # /api/languages
        └── ReviewController.java                # /api/reviews
```

---

## 🎯 Functional Requirements (FR) Traceability Matrix

| FR ID | Description | Controller | Service | JS File | HTML Page |
|---|---|---|---|---|---|
| **FR1** | User Registration | `CustomerController` | `CustomerService` | `auth.js` | `register.html` |
| **FR2** | User Login & Session | `CustomerController` | `CustomerService` | `auth.js` | `login.html` |
| **FR3** | Location / Live Geolocation | `LocationController` | `LocationService` | `location.js` | `index.html`, `booking.html` |
| **FR4** | Search & Browse Movies | `MovieController` | `MovieService` | `movies.js` | `index.html` |
| **FR5** | Select Number of Seats | `SeatController` | `SeatService` | `seats.js` | `booking.html` |
| **FR6** | Select Show Timing | `ShowController` | `ShowService` | `shows.js` | `booking.html` |
| **FR7** | Payment (Card, UPI, NetBanking) | `PaymentController` | `PaymentService` | `payment.js` | `payment.html` |
| **FR8** | 2-D or 3-D Format Selection | `MovieController` | `MovieService` | `movies.js` | `index.html` |
| **FR9** | Ticket Delivery (Email, WhatsApp, Print) | `TicketController` | `TicketService` | `tickets.js` | `tickets.html` |
| **FR10** | Ticket Cancellation & 90% Refund Policy | `TicketController` | `TicketService` | `tickets.js` | `tickets.html` |
| **FR11** | Preferred Language Selection | `LanguageController` | `LanguageService` | `language.js` | `index.html` |
| **FR12** | Ratings & Reviews Submission | `ReviewController` | `ReviewService` | `reviews.js` | `movie.html` |
| **NFR1** | Security, Data Masking & Token Auth | `PaymentController`, `AuthService` | `SecurityUtils` | `common.js` | `payment.html` |
| **NFR2** | SLA (<30s), Caching & Concurrency Lock | `SeatController`, `SeatService` | `MovieService`, `ShowService` | `seats.js` | `booking.html` |
| **NFR3** | 24/7 Availability & 30s Health Polling | `HealthController` | `MaintenanceService` | `common.js` | All Pages |
| **NFR5** | Backup Server (8081) & Maintenance Mode | `AdminController`, `PaymentController` | `MaintenanceService` | `common.js`, `payment.js`, `admin.js` | `admin.html`, `payment.html` |

---

## 🚀 How to Run

### Method 1: Double-Click Batch File (Easiest)
Simply double click `run.bat` in the project root directory.

### Method 2: Command Line (PowerShell)
```powershell
# Set Java 21/17 environment
$env:JAVA_HOME = "C:\Users\AASTHA RAJPUT\.jdks\jdk-21"

# Launch Spring Boot using Maven
& "C:\Users\AASTHA RAJPUT\.jdks\apache-maven-3.9.9\bin\mvn.cmd" spring-boot:run
```

Once running:
* **Web Application:** Open [http://localhost:8080](http://localhost:8080)
* **H2 Database Console:** Open [http://localhost:8080/h2-console](http://localhost:8080/h2-console)  
  * JDBC URL: `jdbc:h2:mem:moviebookingdb`
  * Username: `sa`
  * Password: *(leave empty)*

### Method 3: Running the Backup Standby Server (NFR5.1)
To simulate a high-availability failover standby instance running on a secondary port (8081) with its own file-based H2 database:
```powershell
# Set Java 21/17 environment
$env:JAVA_HOME = "C:\Users\AASTHA RAJPUT\.jdks\jdk-21"

# Launch Spring Boot with the "backup" profile
& "C:\Users\AASTHA RAJPUT\.jdks\apache-maven-3.9.9\bin\mvn.cmd" spring-boot:run -Dspring-boot.run.profiles=backup
```
* **Backup Web Application:** [http://localhost:8081](http://localhost:8081)
* **Backup H2 File Database:** Stored at `./data/cinemabooking_backup.mv.db`
* **Automated Client-Side Failover (NFR5.1):** The frontend's `common.js` monitors network connectivity: if the primary server on port 8080 crashes or becomes unreachable, `Common.apiCall()` and health check polling automatically fall back and redirect all API traffic to port 8081!

---

## 🌐 NFR3.1: How a Real Production Deployment Achieves 24/7 Availability

In an academic environment, we run an embedded Spring Boot instance. However, in a **commercial production deployment** (such as BookMyShow, Fandango, or AMC Theatres), 24/7 uninterrupted uptime (99.99% "Four Nines" availability) is achieved through modern cloud resilience and Site Reliability Engineering (SRE) patterns:

```
                          [ Internet Traffic / Users ]
                                       │
                                       ▼
                     ┌───────────────────────────────────┐
                     │   Global Anycast CDN / Cloudflare │ (DDoS Protection & Static Asset Caching)
                     └─────────────────┬─────────────────┘
                                       │
                                       ▼
                     ┌───────────────────────────────────┐
                     │  High-Availability Load Balancer  │ (AWS ALB / NGINX / Envoy)
                     │  - Continuous /api/health probes  │ (Routes away from unhealthy nodes)
                     └─────────┬───────────────┬─────────┘
                               │               │
               ┌───────────────┴────┐     ┌────┴───────────────┐
               ▼                    ▼     ▼                    ▼
     ┌───────────────────┐ ┌───────────────────┐ ┌───────────────────┐
     │ Availability Zone │ │ Availability Zone │ │ Availability Zone │
     │ Primary Pods (8080│ │ Standby Pods (8081│ │ Standby Replica   │
     │ [App Instance 1]  │ │ [App Instance 2]  │ │ [App Instance 3]  │
     └─────────┬─────────┘ └─────────┬─────────┘ └─────────┬─────────┘
               │                     │                     │
               └───────────────┬─────┴─────────────────────┘
                               ▼
        ┌──────────────────────────────────────────────┐
        │   Multi-AZ Replicated Clustered Database     │
        │   Primary (Read/Write) ──► Read Replicas     │
        │   Automated 30-Second Failover (AWS Aurora)  │
        └──────────────────────────────────────────────┘
```

### Core Architecture Pillars:
1. **Multi-AZ Redundancy (Multiple Availability Zones):**
   - Application servers are never deployed on a single physical machine. They run across 3 geographically separated data centers (e.g. AWS `us-east-1a`, `us-east-1b`, `us-east-1c`). If a power outage or flood strikes one data center, remaining zones handle 100% of traffic without downtime.
2. **Health Check Probes & Smart Load Balancing:**
   - Redundant Load Balancers (AWS Application Load Balancer or NGINX) poll `GET /api/health` every 5–10 seconds.
   - If an instance returns `DOWN` (due to maintenance or memory pressure) or drops TCP packets, the load balancer automatically takes it out of the rotation in milliseconds without user impact.
3. **Zero-Downtime Deployments (Blue/Green & Rolling Updates):**
   - New cinema software releases never take the site down.
   - In a **Blue/Green deployment**, the new version (Green) is deployed and health-checked alongside the live version (Blue). Once verified, the load balancer switches traffic atomically.
   - In Kubernetes, **Rolling Updates** replace pods one at a time, ensuring at least 80% capacity is always serving customers.
4. **Active-Standby Database Clustering & Multi-Region Replication:**
   - The relational database uses managed replication (e.g. AWS Aurora PostgreSQL/MySQL).
   - The primary node handles writes, while read replicas handle catalog searches. If the primary node fails, an automated election promotes a standby replica in under 30 seconds.
5. **Circuit Breakers & Graceful Degradation (NFR5.2):**
   - When downstream payment gateways (e.g. Razorpay, Stripe) undergo maintenance, the application activates **Maintenance Mode**: non-transactional features (reading movie plots, watching trailers, checking locations) stay online, while checkout gracefully notifies users instead of throwing 500 crashes.

---

## 🛠️ NFR3.2 & NFR5.2: Health Check & Maintenance Mode

* **Health Endpoint:** `GET /api/health`
  - Returns `{"status": "UP"}` under normal operation.
  - Returns `{"status": "DOWN", "downtime": true}` when maintenance downtime is activated.
  - Frontend `common.js` polls this endpoint every 30 seconds. If `DOWN` or unreachable, it renders the clear alert banner:  
    `"We're facing technical issues. Please try again shortly."`
* **Admin Maintenance Toggle:**
  - Login to `admin.html` (demo credentials: `admin` / `admin123`).
  - Click **Activate Maintenance Downtime** in the *System Maintenance & Downtime Control* panel.
  - **Payment Rejection:** `POST /api/payments` immediately rejects submissions with HTTP 503 (Service Unavailable).
  - **Pay Button Disabled:** On `payment.html`, the Pay button is greyed out (`opacity: 0.5; cursor: not-allowed;`) with text `"🚫 Payments Disabled (Scheduled Maintenance)"`.

---

---

## 🧪 How to Test for Viva Demonstration

### 1. User Registration & Login (FR1 & FR2)
* Click **Sign In** in the header.
* **Pre-seeded Demo Login:**  
  * Email: `aastha@example.com`  
  * Password: `password123`  
  * Click **Sign In**. Notice the header immediately updates to show `👤 Aastha Rajput` and a Logout button.
* **New Registration:** Click "Register here", fill in the form with a new email, and verify instant registration and login.

### 2. Location & Live GPS Detection (FR3)
* Change the city in the top navigation dropdown (Bangalore, Mumbai, Delhi, Hyderabad).
* Click the **📍 Live** button. Grant GPS permission to let the browser resolve your nearest cinema city.

### 3. Movie Search & Filters (FR4, FR8, FR11)
* **Live Search (FR4):** Type `Kantara` or `Dune` in the top search bar. The movie cards filter instantly.
* **Format Filter (FR8):** Click `2D Format` or `3D RealD` pills on the hero banner.
* **Language Dropdown (FR11):** Select `Kannada`, `Hindi`, or `English` in the top header.

### 4. Movie Details & Trailer Player (UML Display_Trailer & FR12)
* Click **Details & Trailer** on any movie card to navigate to `movie.html`.
* Watch the embedded YouTube trailer.
* Scroll down to submit a 1-5 star rating and comment (FR12).

### 5. Theatre, Timing & Seat Selection (FR6 & FR5)
* Click **Book Tickets** on any movie to open `booking.html`.
* Select a cinema theatre and show timing (FR6).
* Click on vacant seats in the auditorium seat map (e.g. A1, A2). Notice the live seat counter and price subtotal.
* Click **Proceed to Payment**.

### 6. Checkout & Concessions (FR7 & UML RefreshmentCart)
* On `payment.html`, review your booking order.
* Check **🍿 Caramel Popcorn** or **🥤 Coca Cola Zero** to add concessions.
* Switch payment tabs: **Credit/Debit Card**, **UPI Instant Pay**, or **Net Banking**.
* Click **Pay & Confirm Booking**.

### 7. Ticket Confirmation, Sharing & Cancellation (FR9 & FR10)
* Upon payment, you are redirected to `tickets.html`.
* **Print Ticket:** Click **🖨️ Print Ticket** to open clean print preview.
* **Delivery (FR9):** Click **📧 Send Email** or **💬 WhatsApp** to trigger delivery confirmation.
* **Cancellation (FR10):** Click **Cancel Ticket**. Notice the 90% refund notice, seat release back to show inventory, and status change to `CANCELLED`.
