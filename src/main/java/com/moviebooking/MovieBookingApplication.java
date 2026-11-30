package com.moviebooking;

// ============================================================================
// FR number(s) implemented here: Application Entry Point (Foundation)
// Description: Spring Boot main class for the movie-booking system.
// ============================================================================

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * MovieBookingApplication
 * 
 * WHAT IT DOES:
 * Starts the Spring Boot web application, initializes the embedded Tomcat web server,
 * scans components in com.moviebooking.*, and starts the H2 database.
 * 
 * WHY IT IS NEEDED:
 * Standard Java entry point (main method).
 */
@SpringBootApplication
public class MovieBookingApplication {

    public static void main(String[] args) {
        SpringApplication.run(MovieBookingApplication.class, args);
        System.out.println("===============================================================");
        System.out.println(">>> movie-booking Spring Boot application started successfully!");
        System.out.println(">>> Web Portal:        http://localhost:8080");
        System.out.println(">>> H2 Database Console: http://localhost:8080/h2-console");
        System.out.println("===============================================================");
    }
}
