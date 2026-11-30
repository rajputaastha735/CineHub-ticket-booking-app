package com.moviebooking.model;

// ============================================================================
// FR number(s) implemented here: FR1 (Registration), FR2 (Login), FR3 (Address), NFR1 (Security/Privacy)
// Description: Customer entity representing registered system users as defined
//              in the UML Class Diagram, with NFR1 zero-password-leakage protection.
// ============================================================================

import java.util.HashMap;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/*
 * ============================================================================
 * UML CLASS DIAGRAM MAPPING:
 * +-------------------------------------------------------------------------+
 * |                                CUSTOMER                                 |
 * +-------------------------------------------------------------------------+
 * | + Customer_ID / id: Long                                                |
 * | + Name / name: String                                                   |
 * | + Phone_number / phoneNumber: String                                    |
 * | + Email / email: String                                                 |
 * | + Address / address: String                                             |
 * | + passwordHash: String                                                  |
 * +-------------------------------------------------------------------------+
 * | + Registration(): boolean                                               |
 * | + Login(inputEmail, inputPassword): boolean                             |
 * | + Browse(): boolean                                                     |
 * | + Logout(): void                                                        |
 * +-------------------------------------------------------------------------+
 * Associations:
 *  - 1 Customer ---> N (Many) Bookings (Customer places 1 or more bookings)
 *  - 1 Customer ---> N (Many) Reviews  (Customer writes reviews for movies)
 * ============================================================================
 */
@Entity
@Table(name = "customers")
public class Customer {

    // Primary key identifier corresponding to Customer_ID in the UML diagram
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Full name of the customer
    private String name;

    // Contact telephone number (matches UML Phone_number)
    private String phoneNumber;

    // Unique email address used as username
    private String email;

    // Physical home/billing address (matches UML Address)
    private String address;

    // Password / Password hash stored for user authentication (FR1 & FR2, NFR1)
    // @JsonProperty WRITE_ONLY ensures passwordHash is NEVER serialized in any API response
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String passwordHash;

    /**
     * Default no-argument constructor.
     * WHAT IT DOES: Creates empty Customer object.
     * WHY IT IS NEEDED: Required by JPA specification.
     */
    public Customer() {
    }

    /**
     * Parameterized constructor.
     * WHAT IT DOES: Initializes customer attributes.
     * WHY IT IS NEEDED: Simplifies creating user instances in DataLoader and services.
     */
    public Customer(String name, String phoneNumber, String email, String address, String passwordHash) {
        this.name = name;
        this.phoneNumber = phoneNumber;
        this.email = email;
        this.address = address;
        this.passwordHash = passwordHash;
    }

    // ------------------------------------------------------------------------
    // UML Class Diagram Operations
    // ------------------------------------------------------------------------

    /**
     * registration()
     * WHAT IT DOES: Checks if required registration fields are non-null.
     * WHY IT IS NEEDED: Matches the Registration() operation in the UML class diagram.
     */
    public boolean registration() {
        return this.name != null && this.email != null && this.passwordHash != null;
    }

    /**
     * login()
     * WHAT IT DOES: Validates user credentials.
     * WHY IT IS NEEDED: Matches the Login() operation in the UML class diagram.
     */
    public boolean login(String inputEmail, String inputPassword) {
        if (this.email == null || this.passwordHash == null) {
            return false;
        }
        return this.email.equalsIgnoreCase(inputEmail) && this.passwordHash.equals(inputPassword);
    }

    /**
     * browse()
     * WHAT IT DOES: Returns true to indicate permission to browse films.
     * WHY IT IS NEEDED: Matches the Browse() operation in the UML class diagram.
     */
    public boolean browse() {
        return true;
    }

    /**
     * logout()
     * WHAT IT DOES: Terminal session handler.
     * WHY IT IS NEEDED: Matches the Logout() operation in the UML class diagram.
     */
    public void logout() {
        // Session invalidation occurs at the HTTP layer
    }

    // ------------------------------------------------------------------------
    // Standard Getters and Setters (Plain Java, No Lombok)
    // ------------------------------------------------------------------------

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    @JsonIgnore
    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    // Alias getter/setter for compatibility with JSON payloads using "password"
    @JsonIgnore
    public String getPassword() {
        return passwordHash;
    }

    public void setPassword(String password) {
        this.passwordHash = password;
    }

    /**
     * toSafeMap()
     * 
     * WHAT IT DOES:
     * Converts this Customer entity into a sanitized Map representation,
     * strictly omitting sensitive security credentials such as passwordHash.
     * 
     * WHY IT IS NEEDED:
     * Satisfies Non-Functional Requirement NFR1:
     * "User data must not leak: make sure no API response ever includes passwordHash.
     * Add DTO-style response objects or a toSafeMap() method, and comment why."
     * 
     * @return Map containing safe public/profile attributes: id, name, email, phoneNumber, address
     */
    public Map<String, Object> toSafeMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("id", this.id);
        map.put("name", this.name);
        map.put("email", this.email);
        map.put("phoneNumber", this.phoneNumber);
        map.put("phone", this.phoneNumber);
        map.put("address", this.address);
        return map;
    }
}
