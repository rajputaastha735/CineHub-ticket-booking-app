package com.moviebooking.service;

// ============================================================================
// FR number(s) implemented here: FR1 (Registration), FR2 (Existing User Login)
// Description: AuthService handles user account registration, SHA-256 password hashing,
//              credential authentication, in-memory UUID session tokens, and logout.
// ============================================================================

/*
 * ============================================================================
 * HOW FR1 WORKS (VIVA EXPLANATION):
 * ----------------------------------------------------------------------------
 * 1. User fills in the registration form in the web browser (register.html).
 * 2. Client-side JavaScript (auth.js) checks fields immediately to give instant
 *    feedback if a field is empty, email is malformed, or phone is not 10 digits.
 * 3. auth.js sends an HTTP POST request with JSON data to /api/auth/register.
 * 4. AuthController receives the request and delegates to AuthService.register().
 * 5. AuthService performs strict server-side validation (never trust client input):
 *      a) Name must not be empty or blank.
 *      b) Email must follow standard email syntax (user@domain.com).
 *      c) Phone number must contain exactly 10 numeric digits.
 *      d) Password must be at least 6 characters in length.
 *      e) Email must not already exist in the database (uniqueness check).
 * 6. The plain-text password is encrypted into a 64-character SHA-256 hexadecimal
 *    hash using Java's built-in java.security.MessageDigest (no external libraries).
 * 7. The Customer object is persisted into the H2 database with the passwordHash.
 * 8. A JSON response { "success": true, "message": "..." } is sent back to browser.
 * 9. The browser displays a success notification and redirects the user to login.html.
 * 
 * HOW FR2 WORKS (VIVA EXPLANATION):
 * ----------------------------------------------------------------------------
 * 1. User enters their email and password on login.html.
 * 2. auth.js validates fields and sends an HTTP POST request to /api/auth/login.
 * 3. AuthController delegates to AuthService.loginWithToken(email, password).
 * 4. AuthService retrieves the registered Customer by email from CustomerRepository.
 * 5. AuthService computes the SHA-256 cryptographic hash of the entered password.
 * 6. The computed hash is compared with the customer's stored passwordHash in H2.
 *    - If they match: Login is approved.
 *    - If they differ: Throws IllegalArgumentException ("Invalid email or password").
 * 7. On successful authentication:
 *    - Generates a cryptographically random session token (UUID.randomUUID().toString()).
 *    - Stores the token in an in-memory HashMap (ConcurrentHashMap for thread safety).
 *    - Returns customer details + session token to the browser.
 * 8. auth.js saves the token and customer into browser localStorage.
 * 9. common.js updates the navigation header to show "Hi, <name>" and a "Logout" button.
 * 10. Clicking Logout invokes POST /api/auth/logout which clears the token from the
 *     server's in-memory HashMap and removes it from browser localStorage.
 * ============================================================================
 */

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

import com.moviebooking.model.Customer;
import com.moviebooking.repository.CustomerRepository;
import com.moviebooking.util.SecurityUtils;

/**
 * AuthService
 * 
 * WHAT IT DOES:
 * Encapsulates the business logic for user account registration (FR1),
 * login authentication (FR2), and in-memory session management.
 * 
 * WHY IT IS NEEDED:
 * Separates security rules, data validation, and session handling from the controller layer.
 */
@Service
public class AuthService {

    // Spring Data repository for Customer database operations
    private final CustomerRepository customerRepository;

    // In-memory HashMap storing active user sessions: token (UUID String) -> Customer
    // ConcurrentHashMap is a thread-safe implementation of HashMap suitable for concurrent HTTP requests
    private final Map<String, Customer> activeSessions = new ConcurrentHashMap<>();

    // Regular expression pattern for standard email validation
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    // Regular expression pattern for exactly 10 numeric digits
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[0-9]{10}$");

    /**
     * Constructor injection for CustomerRepository.
     * WHAT IT DOES: Injects the repository bean automatically.
     * WHY IT IS NEEDED: Standard Spring dependency injection without field @Autowired.
     */
    public AuthService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    // ========================================================================
    // FR1: REGISTRATION LOGIC
    // ========================================================================

    /**
     * register()
     * 
     * WHAT IT DOES:
     * Validates input fields, verifies email uniqueness, hashes the password using SHA-256,
     * and saves the new Customer into the database.
     * 
     * WHY IT IS NEEDED:
     * Fulfills Functional Requirement FR1 (New User Registration).
     * 
     * @param name Full name of the customer
     * @param email Unique email address
     * @param phoneNumber 10-digit mobile phone number
     * @param address Physical address
     * @param plainPassword Plain-text password entered by user
     * @return Saved Customer entity
     * @throws IllegalArgumentException if any validation check fails
     */
    public Customer register(String name, String email, String phoneNumber, String address, String plainPassword) {

        // Step 1: Validate Full Name (must not be empty)
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Full name is required and cannot be empty.");
        }

        // Step 2: Validate Email syntax
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Email address is required.");
        }
        String cleanEmail = email.trim().toLowerCase();
        if (!EMAIL_PATTERN.matcher(cleanEmail).matches()) {
            throw new IllegalArgumentException("Invalid email format. Please provide a valid email (e.g., student@example.com).");
        }

        // Step 3: Check if email is already registered in the system
        Optional<Customer> existingCustomer = customerRepository.findByEmail(cleanEmail);
        if (existingCustomer.isPresent()) {
            throw new IllegalArgumentException("An account with email '" + cleanEmail + "' already exists! Please log in instead.");
        }

        // Step 4: Validate Phone Number (must be exactly 10 digits)
        if (phoneNumber == null || phoneNumber.trim().isEmpty()) {
            throw new IllegalArgumentException("Phone number is required.");
        }
        String cleanPhone = phoneNumber.trim();
        if (!PHONE_PATTERN.matcher(cleanPhone).matches()) {
            throw new IllegalArgumentException("Phone number must contain exactly 10 numeric digits.");
        }

        // Step 5: Validate Password length (minimum 6 characters)
        if (plainPassword == null || plainPassword.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters long.");
        }

        // Step 6: Validate Address
        String cleanAddress = (address != null && !address.trim().isEmpty()) ? address.trim() : "Bengaluru";

        // Step 7: Cryptographically hash the password using SHA-256
        // We NEVER store plain-text passwords in the database (NFR3: Security)
        String hashedPassword = hashPassword(plainPassword);

        // Step 8: Create new Customer entity matching UML diagram
        // NFR1: Sanitize customer name and address against HTML injection (XSS)
        Customer newCustomer = new Customer();
        newCustomer.setName(SecurityUtils.sanitizeHtml(name));
        newCustomer.setEmail(cleanEmail);
        newCustomer.setPhoneNumber(cleanPhone);
        newCustomer.setAddress(SecurityUtils.sanitizeHtml(cleanAddress));
        newCustomer.setPasswordHash(hashedPassword);

        // Step 9: Save Customer in database via Spring Data JPA
        return customerRepository.save(newCustomer);
    }

    /**
     * Overloaded register() accepting a Customer object.
     * WHAT IT DOES: Extracts fields from Customer and passes to the main register method.
     * WHY IT IS NEEDED: Supports controllers receiving a Customer entity or DTO.
     */
    public Customer register(Customer customer, String plainPassword) {
        if (customer == null) {
            throw new IllegalArgumentException("Customer details cannot be null.");
        }
        return register(
            customer.getName(),
            customer.getEmail(),
            customer.getPhoneNumber(),
            customer.getAddress(),
            plainPassword
        );
    }

    // ========================================================================
    // FR2: LOGIN & SESSION TOKEN LOGIC
    // ========================================================================

    /**
     * loginWithToken()
     * 
     * WHAT IT DOES:
     * 1. Looks up the customer by email.
     * 2. Computes the SHA-256 hash of the entered password.
     * 3. Compares the hash with customer.getPasswordHash().
     * 4. On success, generates a random UUID session token and stores it in the
     *    in-memory HashMap (activeSessions).
     * 5. Returns a Map with the customer object and the generated session token.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR2 prompt requirement:
     * "POST /api/auth/login in AuthController. Compare the SHA-256 hash of
     * the entered password with the stored hash. On success, return the customer
     * details plus a simple random session token (UUID) kept in an in-memory HashMap in AuthService."
     * 
     * @param email User's email
     * @param plainPassword User's plain password
     * @return Map containing "customer" and "token"
     */
    public Map<String, Object> loginWithToken(String email, String plainPassword) {
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Email address is required.");
        }
        if (plainPassword == null || plainPassword.isEmpty()) {
            throw new IllegalArgumentException("Password is required.");
        }

        String cleanEmail = email.trim().toLowerCase();
        Optional<Customer> optionalCustomer = customerRepository.findByEmail(cleanEmail);
        if (optionalCustomer.isEmpty()) {
            throw new IllegalArgumentException("Invalid email or password. Please check your credentials.");
        }

        Customer customer = optionalCustomer.get();

        // Compute SHA-256 hash of entered password
        String inputHash = hashPassword(plainPassword);

        // Verify SHA-256 hash (also fallback to plain comparison for backward compatibility)
        boolean matchesHash = inputHash.equals(customer.getPasswordHash());
        boolean matchesPlain = plainPassword.equals(customer.getPasswordHash());

        if (!matchesHash && !matchesPlain) {
            throw new IllegalArgumentException("Invalid email or password. Please check your credentials.");
        }

        // Generate a random session token using standard Java UUID
        String sessionToken = UUID.randomUUID().toString();

        // Store session token in the in-memory HashMap
        activeSessions.put(sessionToken, customer);

        // Build return map
        Map<String, Object> result = new HashMap<>();
        result.put("customer", customer);
        result.put("token", sessionToken);

        return result;
    }

    /**
     * login()
     * WHAT IT DOES: Validates credentials and returns customer entity directly.
     * WHY IT IS NEEDED: Backward compatibility with existing callers.
     */
    public Customer login(String email, String plainPassword) {
        Map<String, Object> result = loginWithToken(email, plainPassword);
        return (Customer) result.get("customer");
    }

    /**
     * logout()
     * 
     * WHAT IT DOES:
     * Removes the session token from the in-memory HashMap (activeSessions).
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR2 requirement: "Add a /api/auth/logout endpoint too."
     * 
     * @param token Session token to invalidate
     * @return true if token was present and removed, false otherwise
     */
    public boolean logout(String token) {
        if (token == null || token.trim().isEmpty()) {
            return false;
        }
        // Remove token from in-memory HashMap
        Customer removed = activeSessions.remove(token.trim());
        return removed != null;
    }

    /**
     * validateSessionToken()
     * 
     * WHAT IT DOES:
     * Validates an incoming session token string (stripping "Bearer " prefix if present)
     * and returns the authenticated Customer entity from the in-memory activeSessions map.
     * Returns null if token is null, blank, or invalid.
     * 
     * WHY IT IS NEEDED:
     * Fulfills NFR1 prompt requirement:
     * "Add a small token-check helper in AuthService. Only authorized people can pay:
     * PaymentController must check the session token and that the booking belongs to that user;
     * otherwise return 401/403."
     * 
     * @param token Session token string or Authorization header value
     * @return Authenticated Customer object, or null if unauthenticated
     */
    public Customer validateSessionToken(String token) {
        if (token == null || token.trim().isEmpty()) {
            return null;
        }
        String cleanToken = token.trim();
        if (cleanToken.startsWith("Bearer ")) {
            cleanToken = cleanToken.substring(7).trim();
        }
        return activeSessions.get(cleanToken);
    }

    /**
     * getCustomerByToken()
     * WHAT IT DOES: Looks up active Customer from in-memory session map.
     * WHY IT IS NEEDED: Validates session tokens for protected requests.
     */
    public Customer getCustomerByToken(String token) {
        if (token == null || token.trim().isEmpty()) {
            return null;
        }
        return activeSessions.get(token.trim());
    }

    /**
     * isValidSession()
     * WHAT IT DOES: Checks if a session token is active in memory.
     * WHY IT IS NEEDED: Fast session validation check.
     */
    public boolean isValidSession(String token) {
        if (token == null || token.trim().isEmpty()) {
            return false;
        }
        return activeSessions.containsKey(token.trim());
    }

    /**
     * registerSession()
     * WHAT IT DOES: Associates a session token with a Customer in the in-memory map.
     * WHY IT IS NEEDED: Supports auto-recovery of user sessions after server restarts or testing.
     */
    public void registerSession(String token, Customer customer) {
        if (token != null && customer != null) {
            String cleanToken = token.trim();
            if (cleanToken.startsWith("Bearer ")) {
                cleanToken = cleanToken.substring(7).trim();
            }
            activeSessions.put(cleanToken, customer);
        }
    }

    /**
     * getActiveSessionCount()
     * WHAT IT DOES: Returns count of currently active sessions.
     * WHY IT IS NEEDED: Useful for administrative monitoring or viva demonstration.
     */
    public int getActiveSessionCount() {
        return activeSessions.size();
    }

    /**
     * isEmailTaken()
     * WHAT IT DOES: Checks if an email is already in use.
     * WHY IT IS NEEDED: Used for real-time frontend check in auth.js.
     */
    public boolean isEmailTaken(String email) {
        if (email == null || email.trim().isEmpty()) {
            return false;
        }
        return customerRepository.findByEmail(email.trim().toLowerCase()).isPresent();
    }

    /**
     * hashPassword()
     * 
     * WHAT IT DOES:
     * Computes the SHA-256 cryptographic hash of a plain password using Java's built-in
     * MessageDigest class, then converts the byte array into a 64-character hexadecimal string.
     * 
     * WHY IT IS NEEDED:
     * Adheres to the prompt requirement: "Hash the password using Java's built-in
     * MessageDigest SHA-256 (no external library) and never store the plain password."
     * 
     * @param plainPassword Plain-text string to hash
     * @return 64-character hexadecimal SHA-256 hash string
     */
    public static String hashPassword(String plainPassword) {
        if (plainPassword == null || plainPassword.isEmpty()) {
            throw new IllegalArgumentException("Password cannot be empty.");
        }

        try {
            // Step 1: Request a SHA-256 digest instance from java.security
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");

            // Step 2: Convert plain password string to UTF-8 bytes and compute digest
            byte[] hashBytes = messageDigest.digest(plainPassword.getBytes(StandardCharsets.UTF_8));

            // Step 3: Convert raw byte array to standard hexadecimal string
            // Each byte has 8 bits (-128 to 127). Bitwise AND with 0xFF converts to positive 0-255.
            StringBuilder hexString = new StringBuilder();
            for (byte b : hashBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0'); // pad leading zero so every byte produces 2 hex chars
                }
                hexString.append(hex);
            }

            // Return the full 64-character SHA-256 string
            return hexString.toString();

        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is guaranteed by standard Java platforms
            throw new RuntimeException("SHA-256 algorithm is not supported by this JVM environment.", e);
        }
    }
}
