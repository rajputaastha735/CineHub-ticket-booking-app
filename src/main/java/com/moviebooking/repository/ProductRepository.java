package com.moviebooking.repository;

// ============================================================================
// FR number(s) implemented here: Cinema Concessions / Refreshments Feature
// Description: ProductRepository providing queries for food & drink menu items.
// ============================================================================

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.moviebooking.model.Product;

/**
 * ProductRepository
 * 
 * WHAT IT DOES:
 * Data access layer for food/beverage concessions.
 * 
 * WHY IT IS NEEDED:
 * Query snacks and popcorn by category.
 */
@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    /**
     * findByCategoryIgnoreCase()
     * WHAT IT DOES: Filters food items by category.
     * WHY IT IS NEEDED: Powers food tabs in booking/payment screen.
     */
    List<Product> findByCategoryIgnoreCase(String category);
}
