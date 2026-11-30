package com.moviebooking.controller;

// ============================================================================
// FR number(s) implemented here: Cinema Concessions (RefreshmentCart + Product)
// Description: RefreshmentController REST API exposing food & beverage menu items
//              for the seat selection page refreshment panel.
// ============================================================================

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.moviebooking.model.Product;
import com.moviebooking.service.RefreshmentService;

/**
 * RefreshmentController
 * 
 * WHAT IT DOES:
 * Exposes endpoints to retrieve cinema snacks (popcorn, coke, nachos)
 * for the "Add Refreshments" panel on booking.html.
 */
@RestController
@RequestMapping("/api/refreshments")
@CrossOrigin(origins = "*")
public class RefreshmentController {

    private final RefreshmentService refreshmentService;

    public RefreshmentController(RefreshmentService refreshmentService) {
        this.refreshmentService = refreshmentService;
    }

    /**
     * getRefreshments()
     * HTTP: GET /api/refreshments
     * 
     * @param category Optional category filter (Popcorn, Snacks, Beverages)
     * @return List of Product entities
     */
    @GetMapping
    public ResponseEntity<List<Product>> getRefreshments(@RequestParam(required = false) String category) {
        if (category != null && !category.trim().isEmpty()) {
            return ResponseEntity.ok(refreshmentService.getProductsByCategory(category));
        }
        return ResponseEntity.ok(refreshmentService.getAllProducts());
    }
}
