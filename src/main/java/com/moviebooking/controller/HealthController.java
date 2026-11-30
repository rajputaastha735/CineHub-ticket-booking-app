package com.moviebooking.controller;

// ============================================================================
// FR/NFR number(s) implemented here: NFR3.2 (24/7 Availability & System Health Check), NFR5.2 (Maintenance)
// Description: HealthController REST API exposing GET /api/health endpoint
//              reporting system operational status ("UP" or "DOWN").
//              Frontend polls this endpoint every 30 seconds to alert users of downtime.
// ============================================================================

/*
 * ============================================================================
 * HOW NFR3.2 HEALTH MONITORING WORKS (VIVA EXPLANATION):
 * ----------------------------------------------------------------------------
 * 1. HIGH AVAILABILITY HEALTH PROBES (NFR3.2):
 *    - In enterprise microservice architectures, automated orchestrators (such
 *      as Kubernetes liveness/readiness probes, AWS Route53 health checks, or
 *      NGINX load balancers) continuously poll GET /api/health to ensure the
 *      application node is responsive.
 * 
 * 2. HEALTH STATUS SPECIFICATION:
 *    - Status = "UP":
 *        • System is operating normally.
 *        • Database connection is verified via an active count query.
 *        • Maintenance downtime flag is false.
 *    - Status = "DOWN":
 *        • Scheduled maintenance downtime has been activated by an administrator (NFR5.2), OR
 *        • The underlying database or core subsystems are unreachable.
 * 
 * 3. FRONTEND INTEGRATION (30-SECOND POLLING):
 *    - The frontend (common.js) queries GET /api/health every 30 seconds.
 *    - If the response is "DOWN" or the endpoint is unreachable, common.js
 *      immediately reveals a prominent red notification banner:
 *      "We're facing technical issues. Please try again shortly."
 * ============================================================================
 */

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.moviebooking.repository.CustomerRepository;
import com.moviebooking.service.MaintenanceService;

/**
 * HealthController
 * 
 * WHAT IT DOES:
 * Exposes the system health check endpoint GET /api/health.
 * Checks database liveliness and maintenance downtime flag, returning status "UP" or "DOWN".
 * 
 * WHY IT IS NEEDED:
 * Fulfills Non-Functional Requirement NFR3.2:
 * "GET /api/health returns status UP or DOWN, and the frontend polls it every
 * 30 seconds. If DOWN or unreachable, show a clear red banner:
 * 'We're facing technical issues. Please try again shortly.'"
 */
@RestController
@RequestMapping("/api/health")
@CrossOrigin(origins = "*")
public class HealthController {

    private final MaintenanceService maintenanceService;
    private final CustomerRepository customerRepository;

    public HealthController(MaintenanceService maintenanceService, CustomerRepository customerRepository) {
        this.maintenanceService = maintenanceService;
        this.customerRepository = customerRepository;
    }

    /**
     * getHealthStatus()
     * HTTP: GET /api/health
     * 
     * WHAT IT DOES:
     * Evaluates core subsystem health and administrator maintenance flags.
     * Returns "UP" when healthy, or "DOWN" during maintenance/failures.
     * 
     * @return 200 OK with status="UP" or 503 SERVICE_UNAVAILABLE with status="DOWN"
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getHealthStatus() {
        Map<String, Object> response = new HashMap<>();
        response.put("service", "movie-booking");
        response.put("timestamp", System.currentTimeMillis());

        // Check 1: Scheduled Maintenance Downtime Flag (NFR5.2)
        if (maintenanceService.isDowntime()) {
            response.put("status", "DOWN");
            response.put("downtime", true);
            response.put("message", "System is currently undergoing scheduled maintenance downtime.");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(response);
        }

        // Check 2: Database Connectivity Check
        try {
            long customerCount = customerRepository.count();
            response.put("status", "UP");
            response.put("downtime", false);
            response.put("databaseConnected", true);
            response.put("activeCustomers", customerCount);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            // Database unreachable
            response.put("status", "DOWN");
            response.put("downtime", false);
            response.put("databaseConnected", false);
            response.put("error", "Database connection check failed: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(response);
        }
    }
}
