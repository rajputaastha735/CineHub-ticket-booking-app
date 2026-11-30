package com.moviebooking.model;

// ============================================================================
// FR number(s) implemented here: FR3 (Location/City), FR5 (Seating Arrangements)
// Description: Theatre entity representing cinema halls as defined in the UML Class Diagram.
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
 * |                                 THEATRE                                 |
 * +-------------------------------------------------------------------------+
 * | + id: Long                                                              |
 * | + name: String                                                          |
 * | + location: String (City/Area, e.g. "Koramangala, Bengaluru")           |
 * | + seatingRows: int (e.g. 6 rows: A, B, C, D, E, F)                      |
 * | + seatingColumns: int (e.g. 10 columns: 1 to 10)                        |
 * +-------------------------------------------------------------------------+
 * | + Screening(): boolean                                                  |
 * | + getTotalSeats(): int                                                  |
 * +-------------------------------------------------------------------------+
 * Associations:
 *  - 1 Theatre ---> N (Many) Shows (Hosts multiple screenings daily)
 * ============================================================================
 */
@Entity
@Table(name = "theatres")
public class Theatre {

    // Primary key identifier
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Cinema hall name (e.g. PVR Forum Mall, INOX Nexus)
    private String name;

    // City and locality area (matches UML Location: String, e.g. "Koramangala, Bengaluru")
    private String location;

    // Number of seat rows in auditorium (e.g. 6 rows)
    private int seatingRows;

    // Number of seat columns in auditorium (e.g. 10 columns)
    private int seatingColumns;

    /**
     * Default no-argument constructor.
     * WHAT IT DOES: Creates empty Theatre object.
     * WHY IT IS NEEDED: Required by JPA specification.
     */
    public Theatre() {
    }

    /**
     * Parameterized constructor.
     * WHAT IT DOES: Initializes theatre attributes.
     * WHY IT IS NEEDED: Populates cinema venues during database seeding.
     */
    public Theatre(String name, String location, int seatingRows, int seatingColumns) {
        this.name = name;
        this.location = location;
        this.seatingRows = seatingRows;
        this.seatingColumns = seatingColumns;
    }

    // ------------------------------------------------------------------------
    // UML Class Diagram Operations
    // ------------------------------------------------------------------------

    /**
     * screening()
     * WHAT IT DOES: Returns true if theatre is equipped and active for screenings.
     * WHY IT IS NEEDED: Matches Screening() operation from UML diagram.
     */
    public boolean screening() {
        return this.seatingRows > 0 && this.seatingColumns > 0;
    }

    /**
     * getTotalSeats()
     * WHAT IT DOES: Calculates total seating capacity (rows * columns).
     * WHY IT IS NEEDED: Corresponds to Seating Arrangements in the UML class diagram.
     */
    public int getTotalSeats() {
        return this.seatingRows * this.seatingColumns;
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

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public int getSeatingRows() {
        return seatingRows;
    }

    public void setSeatingRows(int seatingRows) {
        this.seatingRows = seatingRows;
    }

    public int getSeatingColumns() {
        return seatingColumns;
    }

    public void setSeatingColumns(int seatingColumns) {
        this.seatingColumns = seatingColumns;
    }
}
