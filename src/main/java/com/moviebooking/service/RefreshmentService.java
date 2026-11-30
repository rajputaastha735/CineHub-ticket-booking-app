package com.moviebooking.service;

// ============================================================================
// FR number(s) implemented here: Cinema Refreshments (Concessions - RefreshmentCart + Product)
// Description: RefreshmentService managing food & drink products (popcorn, coke, nachos)
//              and persistence of customer refreshment carts matching the UML design.
// ============================================================================

/*
 * ============================================================================
 * HOW REFRESHMENTS & REFRESHMENTCART WORK (VIVA EXPLANATION):
 * ----------------------------------------------------------------------------
 * 1. UML CLASS DIAGRAM MAPPING:
 *    - PRODUCTS: Represents available food items (nameOfFoodItems, price, category, imageUrl).
 *    - REFRESHMENT CART: Attached to a Booking (cartId, booking, seatNumber, totalAmount, itemsSummary).
 * 
 * 2. SEAT PAGE INTEGRATION ("Add refreshment" in Activity Diagram):
 *    - On the seat selection screen (booking.html), an "Add Refreshments" panel displays
 *      available snacks (popcorn, coke, nachos) with quantity pickers (+ / -).
 *    - The live refreshments total is added to the ticket price, and passed to checkout.
 *    - When payment is confirmed, PaymentService persists a RefreshmentCart entity
 *      linked to the confirmed booking.
 * ============================================================================
 */

import java.util.List;
import org.springframework.stereotype.Service;

import com.moviebooking.model.Booking;
import com.moviebooking.model.Product;
import com.moviebooking.model.RefreshmentCart;
import com.moviebooking.repository.ProductRepository;
import com.moviebooking.repository.RefreshmentCartRepository;

/**
 * RefreshmentService
 * 
 * WHAT IT DOES:
 * Retrieves available cinema concessions and manages customer refreshment carts.
 * 
 * WHY IT IS NEEDED:
 * Matches the "Add refreshment" activity in the activity diagram and UML REFRESHMENT CART.
 */
@Service
public class RefreshmentService {

    private final ProductRepository productRepository;
    private final RefreshmentCartRepository refreshmentCartRepository;

    public RefreshmentService(ProductRepository productRepository,
                              RefreshmentCartRepository refreshmentCartRepository) {
        this.productRepository = productRepository;
        this.refreshmentCartRepository = refreshmentCartRepository;
    }

    /**
     * getAllProducts()
     * WHAT IT DOES: Returns all available food & beverage items.
     * 
     * @return List of Product entities
     */
    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    /**
     * getProductsByCategory()
     * WHAT IT DOES: Filters products by category (Popcorn, Snacks, Beverages).
     */
    public List<Product> getProductsByCategory(String category) {
        if (category == null || category.trim().isEmpty() || category.equalsIgnoreCase("ALL")) {
            return productRepository.findAll();
        }
        return productRepository.findByCategoryIgnoreCase(category.trim());
    }

    /**
     * createCart()
     * WHAT IT DOES: Saves a RefreshmentCart linked to a confirmed Booking.
     */
    public RefreshmentCart createCart(Booking booking, String seatNumber, double totalAmount, String itemsSummary) {
        String cartId = "CART-" + (booking != null ? booking.getId() : System.currentTimeMillis());
        RefreshmentCart cart = new RefreshmentCart(cartId, booking, seatNumber, totalAmount, itemsSummary);
        return refreshmentCartRepository.save(cart);
    }
}
