package com.moviebooking.controller;

// ============================================================================
// FR number(s) implemented here: FR1 (Registration), FR2 (Login/Logout)
// Description: CustomerController REST API for user registration and authentication.
// ============================================================================

import java.util.HashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.moviebooking.model.Customer;
import com.moviebooking.service.CustomerService;

/**
 * CustomerController
 * 
 * WHAT IT DOES:
 * Exposes REST API endpoints for user registration (POST /api/customers/register)
 * and login (POST /api/customers/login).
 * 
 * WHY IT IS NEEDED:
 * Connects login.html and register.html with the CustomerService backend.
 */
@RestController
@RequestMapping("/api/customers")
@CrossOrigin(origins = "*")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    /**
     * register()
     * WHAT IT DOES: Accepts customer JSON and registers new user.
     * WHY IT IS NEEDED: Fulfills FR1 (User Registration).
     */
    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@RequestBody Customer customer) {
        Map<String, Object> response = new HashMap<>();
        try {
            Customer saved = customerService.registerCustomer(customer);
            response.put("success", true);
            response.put("message", "Registration successful! Welcome to CinemaHub, " + saved.getName());
            // NFR1: Return safe DTO map strictly omitting passwordHash
            response.put("customer", saved.toSafeMap());
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (IllegalArgumentException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }
    }

    /**
     * login()
     * WHAT IT DOES: Verifies credentials and returns customer info.
     * WHY IT IS NEEDED: Fulfills FR2 (User Login).
     */
    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, String> credentials) {
        Map<String, Object> response = new HashMap<>();
        String email = credentials.get("email");
        String password = credentials.get("password");

        try {
            Customer customer = customerService.loginCustomer(email, password);
            response.put("success", true);
            response.put("message", "Login successful! Welcome back, " + customer.getName());
            // NFR1: Return safe DTO map strictly omitting passwordHash
            response.put("customer", customer.toSafeMap());
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }
    }

    /**
     * getProfile()
     * WHAT IT DOES: Returns safe customer details by ID (NFR1: zero passwordHash leakage).
     * WHY IT IS NEEDED: Used in user profile display.
     */
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getProfile(@PathVariable Long id) {
        Customer customer = customerService.getCustomerById(id);
        if (customer != null) {
            return ResponseEntity.ok(customer.toSafeMap());
        }
        return ResponseEntity.notFound().build();
    }
}
