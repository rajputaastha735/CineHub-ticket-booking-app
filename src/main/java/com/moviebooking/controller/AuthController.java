package com.moviebooking.controller;

// ============================================================================
// FR number(s) implemented here: FR1 (Registration), FR2 (Login/Session/Logout)
// Description: AuthController exposes REST API endpoints for user registration,
//              session authentication, and user logout.
// ============================================================================

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.moviebooking.model.Customer;
import com.moviebooking.service.AuthService;

/**
 * AuthController
 * 
 * WHAT IT DOES:
 * Exposes REST API endpoints for user registration and authentication:
 *  - POST /api/auth/register    : Accepts user registration and hashes password via SHA-256.
 *  - POST /api/auth/login       : Verifies SHA-256 password hash, returns customer + random UUID token.
 *  - POST /api/auth/logout      : Invalidates active session token in AuthService HashMap.
 *  - GET  /api/auth/check-email : Real-time email availability checker.
 *  - GET  /api/auth/session     : Validates current session token.
 * 
 * WHY IT IS NEEDED:
 * Fulfills Functional Requirement FR2:
 * "Backend: POST /api/auth/login in AuthController. Compare the SHA-256 hash of
 * the entered password with the stored hash. On success, return the customer
 * details plus a simple random session token (UUID) kept in an in-memory HashMap
 * in AuthService. Add a /api/auth/logout endpoint too."
 */
@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    private final AuthService authService;

    /**
     * Constructor injection for AuthService.
     * WHAT IT DOES: Injects AuthService instance into this controller.
     * WHY IT IS NEEDED: Follows standard Spring Boot dependency injection.
     */
    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * register()
     * 
     * WHAT IT DOES:
     * Receives registration payload, delegates to AuthService.register(), and returns JSON.
     * 
     * WHY IT IS NEEDED:
     * Fulfills Functional Requirement FR1 (New User Registration).
     */
    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@RequestBody Map<String, String> payload) {
        Map<String, Object> response = new HashMap<>();

        try {
            String name = payload.get("name");
            String email = payload.get("email");

            String phoneNumber = payload.get("phoneNumber");
            if (phoneNumber == null || phoneNumber.trim().isEmpty()) {
                phoneNumber = payload.get("phone");
            }

            String address = payload.get("address");
            String city = payload.get("city");
            if (city != null && !city.trim().isEmpty() && address != null && !address.toLowerCase().contains(city.toLowerCase())) {
                address = address + ", " + city;
            }

            String password = payload.get("password");

            // Save new customer with SHA-256 password hash
            Customer savedCustomer = authService.register(name, email, phoneNumber, address, password);

            response.put("success", true);
            response.put("message", "Registration successful! Welcome to CinemaHub, " + savedCustomer.getName() + ".");
            // NFR1: Return safe DTO map strictly omitting passwordHash
            response.put("customer", savedCustomer.toSafeMap());

            return ResponseEntity.status(HttpStatus.CREATED).body(response);

        } catch (IllegalArgumentException ex) {
            response.put("success", false);
            response.put("message", ex.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);

        } catch (Exception ex) {
            response.put("success", false);
            response.put("message", "An unexpected error occurred during registration. Please try again.");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * login()
     * 
     * WHAT IT DOES:
     * Receives login credentials from login.html and auth.js. Compares SHA-256
     * hash of input password with stored hash. On success, generates a random UUID session token,
     * stores it in an in-memory HashMap in AuthService, and returns customer details + token.
     * 
     * WHY IT IS NEEDED:
     * Fulfills Functional Requirement FR2 (Existing User Login).
     * 
     * @param credentials Map with "email" and "password"
     * @return 200 OK with customer + token, or 401 Unauthorized on failure
     */
    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, String> credentials) {
        Map<String, Object> response = new HashMap<>();

        try {
            String email = credentials.get("email");
            String password = credentials.get("password");

            // Delegate authentication and session token generation to AuthService
            Map<String, Object> authResult = authService.loginWithToken(email, password);
            Customer customer = (Customer) authResult.get("customer");
            String token = (String) authResult.get("token");

            response.put("success", true);
            response.put("message", "Login successful! Welcome back, " + customer.getName() + ".");
            // NFR1: Return safe DTO map strictly omitting passwordHash
            response.put("customer", customer.toSafeMap());
            response.put("token", token); // Return UUID session token

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException ex) {
            response.put("success", false);
            response.put("message", ex.getMessage());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);

        } catch (Exception ex) {
            response.put("success", false);
            response.put("message", "Authentication service unavailable. Please try again.");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * logout()
     * 
     * WHAT IT DOES:
     * Removes the active session token from the in-memory HashMap in AuthService.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR2 requirement: "Add a /api/auth/logout endpoint too."
     * 
     * @param payload Optional JSON body containing { "token": "..." }
     * @param authHeader Optional "Authorization: Bearer <token>" header
     * @return 200 OK confirming logout
     */
    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> logout(
            @RequestBody(required = false) Map<String, String> payload,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        Map<String, Object> response = new HashMap<>();
        String token = null;

        // 1. Try to extract token from JSON body
        if (payload != null && payload.containsKey("token")) {
            token = payload.get("token");
        }

        // 2. Fallback to Authorization header if not in body
        if ((token == null || token.trim().isEmpty()) && authHeader != null && authHeader.startsWith("Bearer ")) {
            token = authHeader.substring(7).trim();
        }

        // 3. Invalidate session token in AuthService in-memory HashMap
        if (token != null && !token.trim().isEmpty()) {
            authService.logout(token);
        }

        response.put("success", true);
        response.put("message", "Logged out successfully. Session terminated.");
        return ResponseEntity.ok(response);
    }

    /**
     * checkEmail()
     * 
     * WHAT IT DOES:
     * Checks if an email is already registered in the system.
     * 
     * WHY IT IS NEEDED:
     * Allows auth.js to show inline validation warning while the user is typing.
     */
    @GetMapping("/check-email")
    public ResponseEntity<Map<String, Object>> checkEmail(@RequestParam String email) {
        Map<String, Object> response = new HashMap<>();
        boolean taken = authService.isEmailTaken(email);
        response.put("email", email);
        response.put("taken", taken);
        return ResponseEntity.ok(response);
    }

    /**
     * checkSession()
     * 
     * WHAT IT DOES:
     * Validates whether a given session token is still active in memory.
     * 
     * WHY IT IS NEEDED:
     * Allows frontend to verify session validity on page reload.
     */
    @GetMapping("/session")
    public ResponseEntity<Map<String, Object>> checkSession(@RequestParam String token) {
        Map<String, Object> response = new HashMap<>();
        boolean valid = authService.isValidSession(token);
        Customer customer = valid ? authService.getCustomerByToken(token) : null;

        response.put("valid", valid);
        // NFR1: Return safe DTO map strictly omitting passwordHash
        response.put("customer", customer != null ? customer.toSafeMap() : null);
        return ResponseEntity.ok(response);
    }
}
