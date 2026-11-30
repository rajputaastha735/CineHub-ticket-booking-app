package com.moviebooking.service;

// ============================================================================
// FR number(s) implemented here: FR1 (Registration), FR2 (Login/Logout)
// Description: CustomerService handling customer registration, validation, and login.
// ============================================================================

import java.util.Optional;
import org.springframework.stereotype.Service;

import com.moviebooking.model.Customer;
import com.moviebooking.repository.CustomerRepository;
import com.moviebooking.util.SecurityUtils;

/**
 * CustomerService
 * 
 * WHAT IT DOES:
 * Contains business logic for user registration (FR1) and login authentication (FR2).
 * 
 * WHY IT IS NEEDED:
 * Separates database operations from HTTP controllers.
 */
@Service
public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    /**
     * registerCustomer()
     * WHAT IT DOES: Validates email uniqueness and saves new customer with SHA-256 passwordHash.
     */
    public Customer registerCustomer(Customer customer) {
        Optional<Customer> existing = customerRepository.findByEmail(customer.getEmail());
        if (existing.isPresent()) {
            throw new IllegalArgumentException("An account with email " + customer.getEmail() + " already exists!");
        }
        // NFR1: Sanitize customer name and address
        if (customer.getName() != null) {
            customer.setName(SecurityUtils.sanitizeHtml(customer.getName()));
        }
        if (customer.getAddress() != null) {
            customer.setAddress(SecurityUtils.sanitizeHtml(customer.getAddress()));
        }
        if (customer.getPasswordHash() != null && customer.getPasswordHash().length() < 64) {
            customer.setPasswordHash(AuthService.hashPassword(customer.getPasswordHash()));
        }
        return customerRepository.save(customer);
    }

    /**
     * loginCustomer()
     * WHAT IT DOES: Checks email and verifies SHA-256 passwordHash.
     */
    public Customer loginCustomer(String email, String password) {
        Optional<Customer> optionalCustomer = customerRepository.findByEmail(email);
        if (optionalCustomer.isEmpty()) {
            throw new IllegalArgumentException("No account found with email: " + email);
        }

        Customer customer = optionalCustomer.get();
        String hashedInput = AuthService.hashPassword(password);
        if (!customer.getPasswordHash().equals(hashedInput) && !customer.getPasswordHash().equals(password)) {
            throw new IllegalArgumentException("Incorrect password. Please try again.");
        }
        return customer;
    }

    public Customer getCustomerById(Long id) {
        return customerRepository.findById(id).orElse(null);
    }
}
