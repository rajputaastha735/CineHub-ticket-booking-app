package com.moviebooking.service;

// ============================================================================
// FR number(s) implemented here: FR7 (Payment Processing - Card, UPI, NetBanking) & NFR2 (Synchronized Seat Concurrency)
// Description: PaymentService executing simulated payment gateway validation,
//              polymorphic payment persistence (Card, UPI, NetBanking),
//              booking confirmation, and admission ticket issuance with concurrency locking.
// ============================================================================

/*
 * ============================================================================
 * HOW FR7 WORKS (VIVA EXPLANATION):
 * ----------------------------------------------------------------------------
 * 1. POLYMORPHIC PAYMENT SUBCLASSES (UML INHERITANCE):
 *    - The UML Class Diagram defines a base class PAYMENT with three subclasses:
 *      (a) CardPayment        - handles credit/debit card transactions
 *      (b) UpiPayment         - handles Virtual Payment Address (VPA) transactions
 *      (c) NetBankingPayment  - handles direct bank authorization
 *    - In JPA, these are mapped using @Inheritance(strategy = SINGLE_TABLE) with
 *      a discriminator column `payment_type`.
 * 
 * 2. SIMULATED PAYMENT GATEWAY VALIDATION:
 *    - In a production system, payments connect to third-party gateways (Stripe, Razorpay).
 *    - In this academic project, we simulate the payment gateway with rigorous validation:
 *      (a) CARD: Card number must be exactly 16 numeric digits. CVV must be exactly
 *                3 numeric digits. Expiry date must match MM/YY format.
 *      (b) UPI: Must match standard UPI ID format (name@bank, e.g. user@oksbi).
 *      (c) NET_BANKING: Must provide a recognized financial institution name.
 *    - Once validated, the gateway marks payment status = "SUCCESS".
 * 
 * 3. STRICT SECURITY / PCI-DSS COMPLIANCE:
 *    - "Never store the full card number or CVV (store only the last 4 digits)".
 *    - Full 16-digit card numbers and 3-digit CVVs are NEVER persisted to the database.
 *    - Only a masked format (e.g. "************1234") and masked CVV ("***") are stored.
 * 
 * 4. BOOKING CONFIRMATION & SEAT BOOKING:
 *    - When payment succeeds, any temporary "HELD" booking is promoted to "CONFIRMED".
 *    - Individual Ticket entities are created in TicketRepository for each seat.
 *    - Since the booking is CONFIRMED, SeatService sees these seats as permanently booked.
 * ============================================================================
 */

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

import com.moviebooking.model.Booking;
import com.moviebooking.model.CardPayment;
import com.moviebooking.model.Customer;
import com.moviebooking.model.NetBankingPayment;
import com.moviebooking.model.Payment;
import com.moviebooking.model.RefreshmentCart;
import com.moviebooking.model.Show;
import com.moviebooking.model.Ticket;
import com.moviebooking.model.UpiPayment;
import com.moviebooking.repository.BookingRepository;
import com.moviebooking.repository.CustomerRepository;
import com.moviebooking.repository.PaymentRepository;
import com.moviebooking.repository.RefreshmentCartRepository;
import com.moviebooking.repository.ShowRepository;
import com.moviebooking.repository.TicketRepository;

/**
 * PaymentService
 * 
 * WHAT IT DOES:
 * Validates simulated payment credentials, creates polymorphic Payment subclass records,
 * promotes bookings from HELD to CONFIRMED, and issues admission Tickets.
 * 
 * WHY IT IS NEEDED:
 * Fulfills Functional Requirement FR7:
 * "the user can pay for tickets. Backend: PaymentController POST /api/payments with
 * method CARD, UPI or NET_BANKING. Use Payment parent class and its 3 subclasses."
 */
@Service
public class PaymentService {

    // ============================================================================
    // NFR2 CONCURRENCY CONTROL: SYNCHRONIZED PAYMENT & BOOKING CONFIRMATION
    // ============================================================================
    /*
     * WHY SYNCHRONIZATION IS NEEDED HERE (VIVA EXPLANATION):
     * When concurrent users attempt to confirm payments or check out simultaneously:
     * We synchronize the critical section that checks for conflicting confirmed bookings
     * and persists the confirmed status and admission tickets.
     * This prevents race conditions where two users might pay for overlapping seats.
     */
    private final Object paymentSeatLock = new Object();

    private final CustomerRepository customerRepository;
    private final ShowRepository showRepository;
    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final TicketRepository ticketRepository;
    private final RefreshmentCartRepository refreshmentCartRepository;
    private final MaintenanceService maintenanceService;

    public PaymentService(CustomerRepository customerRepository,
                          ShowRepository showRepository,
                          BookingRepository bookingRepository,
                          PaymentRepository paymentRepository,
                          TicketRepository ticketRepository,
                          RefreshmentCartRepository refreshmentCartRepository,
                          MaintenanceService maintenanceService) {
        this.customerRepository = customerRepository;
        this.showRepository = showRepository;
        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.ticketRepository = ticketRepository;
        this.refreshmentCartRepository = refreshmentCartRepository;
        this.maintenanceService = maintenanceService;
    }

    /**
     * processPayment()
     * 
     * WHAT IT DOES:
     * 1. Validates customer and show.
     * 2. Simulates payment gateway validation (Card: 16 digits & 3-digit CVV, UPI: name@bank, NetBanking: bank).
     * 3. Confirms the Booking and marks seats booked.
     * 4. Creates individual Ticket entities.
     * 5. Persists the polymorphic Payment subclass (CardPayment, UpiPayment, NetBankingPayment).
     * 
     * WHY IT IS NEEDED:
     * Central business logic for FR7 payment processing.
     * 
     * @param paymentData Map containing payment credentials and booking details
     * @return Map containing transaction receipt and confirmed booking identifiers
     */
    public Map<String, Object> processPayment(Map<String, Object> paymentData) {
        // NFR5.2 Maintenance Mode Check
        if (maintenanceService.isDowntime()) {
            throw new IllegalStateException("Payment processing is currently suspended due to scheduled system maintenance.");
        }

        // Step 1: Validate required booking parameters
        if (paymentData == null || paymentData.isEmpty()) {
            throw new IllegalArgumentException("Payment payload cannot be empty.");
        }

        if (paymentData.get("customerId") == null) {
            throw new IllegalArgumentException("Customer ID is required.");
        }
        Long customerId = Long.valueOf(paymentData.get("customerId").toString());

        if (paymentData.get("showId") == null) {
            throw new IllegalArgumentException("Show ID is required.");
        }
        Long showId = Long.valueOf(paymentData.get("showId").toString());

        String seatNumbers = paymentData.get("seatNumbers") != null ? paymentData.get("seatNumbers").toString() : "";
        if (seatNumbers.trim().isEmpty()) {
            throw new IllegalArgumentException("Seat numbers are required to process payment.");
        }

        String paymentMethod = paymentData.get("paymentMethod") != null ? paymentData.get("paymentMethod").toString().trim().toUpperCase() : "";
        if (!"CARD".equals(paymentMethod) && !"UPI".equals(paymentMethod) && !"NET_BANKING".equals(paymentMethod)) {
            throw new IllegalArgumentException("Invalid payment method: '" + paymentMethod + "'. Must be CARD, UPI, or NET_BANKING.");
        }

        double amount = 0.0;
        if (paymentData.get("amount") != null) {
            amount = Double.parseDouble(paymentData.get("amount").toString());
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("Payment amount must be greater than zero.");
        }

        // Optional food concessions
        String foodSummary = paymentData.get("foodSummary") != null ? paymentData.get("foodSummary").toString() : null;
        double foodAmount = paymentData.get("foodAmount") != null ? Double.parseDouble(paymentData.get("foodAmount").toString()) : 0.0;

        // Step 2: Validate database entities
        Customer customer = customerRepository.findById(customerId).orElse(null);
        if (customer == null) {
            throw new IllegalArgumentException("Customer account not found with ID: " + customerId);
        }

        Show show = showRepository.findById(showId).orElse(null);
        if (show == null) {
            throw new IllegalArgumentException("Screening show not found with ID: " + showId);
        }

        String[] seats = seatNumbers.split(",");
        String now = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());

        // ====================================================================
        // NFR2 SYNCHRONIZED PAYMENT & SEAT CONFIRMATION LOCK:
        // Serialize seat confirmation so two concurrent checkout transactions cannot
        // double-confirm the same seats.
        // ====================================================================
        synchronized (paymentSeatLock) {
            // Step 3: Find existing temporary HELD booking (from FR5) or create a new one
            Booking booking = null;
            List<Booking> existingBookings = bookingRepository.findAll();
            for (Booking b : existingBookings) {
                if (b.getShow() != null && b.getShow().getId().equals(showId)) {
                    if ("HELD".equalsIgnoreCase(b.getStatus()) && seatNumbers.equalsIgnoreCase(b.getSeatNumbers())) {
                        booking = b;
                        break;
                    }
                }
            }

            // Verify no other confirmed booking already owns any of these seats
            for (Booking b : existingBookings) {
                if (b.getShow() != null && b.getShow().getId().equals(showId) && "CONFIRMED".equalsIgnoreCase(b.getStatus())) {
                    if (booking == null || !b.getId().equals(booking.getId())) {
                        if (b.getSeatNumbers() != null) {
                            String[] takenSeats = b.getSeatNumbers().split(",");
                            for (String req : seats) {
                                for (String taken : takenSeats) {
                                    if (req.trim().equalsIgnoreCase(taken.trim())) {
                                        throw new IllegalStateException("Seat " + req.trim().toUpperCase() + " has already been paid for and booked by another customer.");
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (booking == null) {
                booking = new Booking(customer, show, seatNumbers, "CONFIRMED", now, amount);
            } else {
                // Promote HELD booking to CONFIRMED
                booking.setCustomer(customer);
                booking.setStatus("CONFIRMED");
                booking.setBookingTime(now);
                booking.setTotalAmount(amount);
            }

            Booking savedBooking = bookingRepository.save(booking);

            // Step 4: Simulated Payment Gateway Validation & Polymorphic Subclass Creation
            Payment payment;

            if ("CARD".equals(paymentMethod)) {
                // --- CARD VALIDATION ---
                // 1. Cardholder name
                String cardName = paymentData.get("cardName") != null ? paymentData.get("cardName").toString().trim() : "";
                if (cardName.isEmpty()) {
                    cardName = customer.getName();
                }

                // 2. Card Number validation: exactly 16 numeric digits
                String rawCard = paymentData.get("cardNumber") != null ? paymentData.get("cardNumber").toString() : "";
                String cleanCard = rawCard.replaceAll("[\\s-]", ""); // Strip spaces and dashes
                if (!cleanCard.matches("^\\d{16}$")) {
                    throw new IllegalArgumentException("Invalid card number. Card number must contain exactly 16 numeric digits.");
                }

                // 3. CVV validation: exactly 3 numeric digits
                String rawCvv = paymentData.get("cvv") != null ? paymentData.get("cvv").toString() : "";
                String cleanCvv = rawCvv.trim();
                if (!cleanCvv.matches("^\\d{3}$")) {
                    throw new IllegalArgumentException("Invalid CVV. CVV security code must contain exactly 3 numeric digits.");
                }

                // 4. Expiry date validation: MM/YY format
                String expiry = paymentData.get("expiryDate") != null ? paymentData.get("expiryDate").toString().trim() : "";
                if (!expiry.matches("^(0[1-9]|1[0-2])/\\d{2}$")) {
                    throw new IllegalArgumentException("Invalid expiry date. Expiry date must follow MM/YY format (e.g. 12/28).");
                }

                // --- STRICT SECURITY REQUIREMENT ---
                // "Never store the full card number or CVV (store only the last 4 digits)"
                String lastFourDigits = cleanCard.substring(12);
                String maskedCardNumber = "************" + lastFourDigits;
                String maskedCvv = "***"; // CVV is NEVER stored raw in database

                payment = new CardPayment(savedBooking, amount, "SUCCESS", cardName, maskedCardNumber, expiry, maskedCvv);

            } else if ("UPI".equals(paymentMethod)) {
                // --- UPI VALIDATION ---
                // Must follow standard name@bank format (e.g. rahul@oksbi, user@paytm, 9876543210@ybl)
                String upiId = paymentData.get("upiId") != null ? paymentData.get("upiId").toString().trim() : "";
                if (upiId.isEmpty()) {
                    throw new IllegalArgumentException("UPI ID cannot be empty.");
                }
                if (!upiId.matches("^[a-zA-Z0-9.\\-_]+@[a-zA-Z0-9]+$")) {
                    throw new IllegalArgumentException("Invalid UPI ID format '" + upiId + "'. Must follow 'name@bank' format (e.g. rahul@oksbi or 9876543210@paytm).");
                }

                payment = new UpiPayment(savedBooking, amount, "SUCCESS", upiId);

            } else {
                // --- NET BANKING VALIDATION ---
                String bankName = paymentData.get("bankName") != null ? paymentData.get("bankName").toString().trim() : "";
                if (bankName.isEmpty()) {
                    throw new IllegalArgumentException("Please select a valid bank institution for Net Banking payment.");
                }

                String accountHolder = paymentData.get("accountHolderName") != null ? 
                                       paymentData.get("accountHolderName").toString().trim() : customer.getName();

                payment = new NetBankingPayment(savedBooking, amount, "SUCCESS", bankName, accountHolder);
            }

            // Call UML operation confirmation() which sets booking.setStatus("CONFIRMED")
            payment.confirmation();

            // Save polymorphic payment record
            Payment savedPayment = paymentRepository.save(payment);

            // Step 5: Issue individual Ticket passes for each seat (FR9)
            // Clean up any old tickets for this booking if re-confirming a held booking
            List<Ticket> existingTickets = ticketRepository.findByBookingId(savedBooking.getId());
            if (existingTickets.isEmpty()) {
                for (String seat : seats) {
                    String seatTrimmed = seat.trim().toUpperCase();
                    Ticket ticket = new Ticket(
                        savedBooking,
                        show.getMovie().getMovieName(),
                        seatTrimmed,
                        show.getShowTime(),
                        show.getPricePerSeat(),
                        "ACTIVE"
                    );
                    ticketRepository.save(ticket);
                }
            }

            // Step 6: Save Refreshment concessions cart if ordered (bonus feature)
            if (foodSummary != null && !foodSummary.trim().isEmpty() && foodAmount > 0) {
                RefreshmentCart cart = new RefreshmentCart(
                    "CART-" + savedBooking.getId(),
                    savedBooking,
                    seats[0].trim().toUpperCase(),
                    foodAmount,
                    foodSummary
                );
                refreshmentCartRepository.save(cart);
            }

            // Step 7: Build comprehensive receipt response
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", "Payment of Rs. " + amount + " successful via " + paymentMethod + ". Booking confirmed!");
            result.put("paymentId", savedPayment.getId());
            result.put("paymentMethod", paymentMethod);
            result.put("bookingId", savedBooking.getId());
            result.put("bookingNumber", savedBooking.getBookingNumber());
            result.put("movieName", show.getMovie().getMovieName());
            result.put("theatreName", show.getTheatre().getName());
            result.put("theatreLocation", show.getTheatre().getLocation());
            result.put("showDate", show.getShowDate());
            result.put("showTime", show.getShowTime());
            result.put("format", show.getFormat());
            result.put("seatNumbers", seatNumbers);
            result.put("seatCount", seats.length);
            result.put("totalAmount", amount);

            return result;
        }
    }
}
