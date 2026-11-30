package com.moviebooking.service;

// ============================================================================
// FR number(s) implemented here: FR1 (Registration) & FR2 (Login & Session Authentication)
// Description: Unit & Integration tests for AuthService verifying user registration,
//              SHA-256 password hashing, credential authentication, and session tokens.
// ============================================================================

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.moviebooking.model.Customer;
import com.moviebooking.repository.CustomerRepository;

/**
 * AuthServiceTest
 * 
 * Verifies core security and authentication behavior:
 * 1. Valid customer registration and password encryption.
 * 2. Rejection of duplicate email addresses.
 * 3. Input validation for phone numbers and short passwords.
 * 4. Login authentication with password verification.
 * 5. Rejection of invalid credentials.
 * 6. In-memory UUID session token lifecycle (issue, validate, logout).
 */
@SpringBootTest
public class AuthServiceTest {

    @Autowired
    private AuthService authService;

    @Autowired
    private CustomerRepository customerRepository;

    @Test
    @DisplayName("FR1 Positive: Register new customer with valid inputs")
    public void testRegister_Success() {
        String uniqueEmail = "user_" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        Customer customer = authService.register(
            "Test User",
            uniqueEmail,
            "9988776655",
            "MG Road, Bengaluru",
            "secretPass123"
        );

        assertNotNull(customer);
        assertNotNull(customer.getId());
        assertEquals("Test User", customer.getName());
        assertEquals(uniqueEmail, customer.getEmail());
        assertEquals("9988776655", customer.getPhoneNumber());

        // Password must be hashed (never stored plain-text)
        assertNotEquals("secretPass123", customer.getPasswordHash());
        assertEquals(64, customer.getPasswordHash().length()); // SHA-256 hex is 64 chars
    }

    @Test
    @DisplayName("FR1 Negative: Reject registration when email already exists")
    public void testRegister_DuplicateEmail_ThrowsException() {
        // "aastha@example.com" is seeded by DataLoader
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            authService.register(
                "Aastha Duplicate",
                "aastha@example.com",
                "9876543210",
                "Bengaluru",
                "password123"
            );
        });

        assertTrue(ex.getMessage().contains("already exists"), 
            "Expected duplicate email message, got: " + ex.getMessage());
    }

    @Test
    @DisplayName("FR1 Negative: Reject registration with invalid 9-digit phone number")
    public void testRegister_InvalidPhone_ThrowsException() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            authService.register(
                "Invalid Phone User",
                "phone_test@example.com",
                "123456789", // only 9 digits
                "Bengaluru",
                "password123"
            );
        });

        assertTrue(ex.getMessage().contains("10 numeric digits"),
            "Expected 10-digit validation message, got: " + ex.getMessage());
    }

    @Test
    @DisplayName("FR1 Negative: Reject registration with short password (< 6 chars)")
    public void testRegister_ShortPassword_ThrowsException() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            authService.register(
                "Short Pass User",
                "short_pass@example.com",
                "9876543210",
                "Bengaluru",
                "12345" // only 5 characters
            );
        });

        assertTrue(ex.getMessage().contains("at least 6 characters"),
            "Expected password length message, got: " + ex.getMessage());
    }

    @Test
    @DisplayName("FR2 Positive: Login with registered email and correct password")
    public void testLogin_Success() {
        // "aastha@example.com" / "password123" seeded by DataLoader
        Map<String, Object> result = authService.loginWithToken("aastha@example.com", "password123");

        assertNotNull(result);
        Customer customer = (Customer) result.get("customer");
        assertNotNull(customer);
        assertEquals("aastha@example.com", customer.getEmail());
        assertNotNull(result.get("token"));

        String token = (String) result.get("token");
        assertTrue(token.length() > 20); // Valid UUID token

        // Verify token is active in memory
        assertTrue(authService.isValidSession(token));
        assertNotNull(authService.validateSessionToken(token));
    }

    @Test
    @DisplayName("FR2 Negative: Reject login when password is incorrect")
    public void testLogin_WrongPassword_ThrowsException() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            authService.loginWithToken("aastha@example.com", "wrongPassword999");
        });

        assertTrue(ex.getMessage().contains("Invalid email or password"));
    }

    @Test
    @DisplayName("FR2 Negative: Reject login for unregistered email")
    public void testLogin_UnregisteredEmail_ThrowsException() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            authService.loginWithToken("nobody_exists_12345@example.com", "password123");
        });

        assertTrue(ex.getMessage().contains("Invalid email or password"));
    }

    @Test
    @DisplayName("FR2 Positive: Token validation and logout session invalidation")
    public void testSessionToken_ValidationAndLogout() {
        Map<String, Object> result = authService.loginWithToken("rahul@example.com", "password123");
        String token = (String) result.get("token");

        // Token must be valid after login
        assertTrue(authService.isValidSession(token));
        assertNotNull(authService.getCustomerByToken(token));

        // Logout must invalidate the token
        authService.logout(token);
        assertFalse(authService.isValidSession(token));
        assertFalse(authService.isValidSession("non-existent-fake-token"));
    }
}
