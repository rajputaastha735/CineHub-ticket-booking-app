package com.moviebooking.repository;

// ============================================================================
// FR number(s) implemented here: FR1 (Registration), FR2 (Login)
// Description: CustomerRepository interface providing database queries for customers.
// ============================================================================

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.moviebooking.model.Customer;

/**
 * CustomerRepository
 * 
 * WHAT IT DOES:
 * Data access layer for Customer entity in H2 database.
 * 
 * WHY IT IS NEEDED:
 * Spring Data JPA auto-generates SQL queries for saving and looking up users.
 */
@Repository
public interface CustomerRepository extends JpaRepository<Customer, Long> {

    /**
     * findByEmail()
     * WHAT IT DOES: Finds customer by email.
     * WHY IT IS NEEDED: Used in login verification (FR2) and duplicate registration check (FR1).
     */
    Optional<Customer> findByEmail(String email);
}
