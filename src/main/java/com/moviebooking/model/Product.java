package com.moviebooking.model;

// ============================================================================
// FR number(s) implemented here: Cinema Refreshments (Concessions)
// Description: Product entity representing food & beverage concessions (PRODUCTS)
//              as defined in the UML Class Diagram.
// ============================================================================

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/*
 * ============================================================================
 * UML CLASS DIAGRAM MAPPING:
 * +-------------------------------------------------------------------------+
 * |                                 PRODUCTS                                |
 * +-------------------------------------------------------------------------+
 * | + id: Long                                                              |
 * | + Name_of_food_Items / nameOfFoodItems: String                          |
 * | + Price / price: double                                                 |
 * | + category: String                                                      |
 * | + imageUrl: String                                                      |
 * | + description: String                                                   |
 * +-------------------------------------------------------------------------+
 * | + Display_Food_Item() / displayFoodItem(): String                       |
 * | + Add_Food_Items() / addFoodItems(): boolean                            |
 * +-------------------------------------------------------------------------+
 * Associations:
 *  - N (Many) Products in 1 RefreshmentCart (Composition / Aggregation in UML)
 * ============================================================================
 */
@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Item name (matches UML Name_of_food_Items)
    private String nameOfFoodItems;

    // Concession category (Popcorn, Snacks, Beverages, Combos)
    private String category;

    // Price in INR (matches UML Price)
    private double price;

    // Product image URL
    private String imageUrl;

    // Description
    private String description;

    public Product() {
    }

    public Product(String nameOfFoodItems, String category, double price, String imageUrl, String description) {
        this.nameOfFoodItems = nameOfFoodItems;
        this.category = category;
        this.price = price;
        this.imageUrl = imageUrl;
        this.description = description;
    }

    // ------------------------------------------------------------------------
    // UML Operations
    // ------------------------------------------------------------------------

    /**
     * displayFoodItem()
     * WHAT IT DOES: Formats item name and cost.
     * WHY IT IS NEEDED: Implements Display_Food_Item() from UML diagram.
     */
    public String displayFoodItem() {
        return this.nameOfFoodItems + " (Rs. " + this.price + ") - " + this.category;
    }

    /**
     * addFoodItems()
     * WHAT IT DOES: Validates product properties before saving.
     * WHY IT IS NEEDED: Implements Add_Food_Items() from UML diagram.
     */
    public boolean addFoodItems() {
        return this.nameOfFoodItems != null && this.price > 0;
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

    public String getNameOfFoodItems() {
        return nameOfFoodItems;
    }

    public String getName() {
        return nameOfFoodItems;
    }

    public void setNameOfFoodItems(String nameOfFoodItems) {
        this.nameOfFoodItems = nameOfFoodItems;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
