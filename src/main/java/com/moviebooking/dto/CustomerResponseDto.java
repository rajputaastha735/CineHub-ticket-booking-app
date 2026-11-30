package com.moviebooking.dto;

// ============================================================================
// FR number(s) implemented here: NFR1 (Security & Data Leakage Prevention)
// Description: CustomerResponseDto safe data transfer object for customer profile
//              attributes, ensuring passwordHash is NEVER exposed in API responses.
// ============================================================================

/*
 * ============================================================================
 * WHY THIS DTO IS NEEDED (VIVA EXPLANATION):
 * ----------------------------------------------------------------------------
 * 1. ZERO DATA LEAKAGE:
 *    - Domain entities (such as Customer) represent database tables and contain
 *      private internal fields like passwordHash.
 *    - Returning domain entities directly in REST controllers risks accidental
 *      exposure of passwordHash in JSON payloads.
 *    - This Data Transfer Object (DTO) pattern guarantees that only safe public
 *      attributes (id, name, email, phoneNumber, address) are serialized.
 * ============================================================================
 */

import java.util.HashMap;
import java.util.Map;

import com.moviebooking.model.Customer;

/**
 * CustomerResponseDto
 * 
 * WHAT IT DOES:
 * Encapsulates safe customer profile information for API responses.
 * 
 * WHY IT IS NEEDED:
 * Fulfills NFR1 prompt requirement:
 * "User data must not leak: make sure no API response ever includes passwordHash.
 * Add DTO-style response objects or a toSafeMap() method, and comment why."
 */
public class CustomerResponseDto {

    private Long id;
    private String name;
    private String phoneNumber;
    private String email;
    private String address;

    public CustomerResponseDto() {
    }

    public CustomerResponseDto(Long id, String name, String phoneNumber, String email, String address) {
        this.id = id;
        this.name = name;
        this.phoneNumber = phoneNumber;
        this.email = email;
        this.address = address;
    }

    /**
     * fromCustomer()
     * Factory method creating a safe DTO from a Customer entity.
     */
    public static CustomerResponseDto fromCustomer(Customer customer) {
        if (customer == null) {
            return null;
        }
        return new CustomerResponseDto(
                customer.getId(),
                customer.getName(),
                customer.getPhoneNumber(),
                customer.getEmail(),
                customer.getAddress()
        );
    }

    /**
     * toSafeMap()
     * Converts to Map representation.
     */
    public Map<String, Object> toSafeMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("id", this.id);
        map.put("name", this.name);
        map.put("phoneNumber", this.phoneNumber);
        map.put("phone", this.phoneNumber);
        map.put("email", this.email);
        map.put("address", this.address);
        return map;
    }

    // Standard Getters and Setters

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
}
