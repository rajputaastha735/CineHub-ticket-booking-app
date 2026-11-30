package com.moviebooking.service;

// ============================================================================
// FR number(s) implemented here: FR7 (Payment Processing), FR9 (Ticket Delivery), NFR1 (Security) & NFR5 (Maintenance)
// Description: Unit & Integration tests for PaymentService verifying polymorphic
//              payments (Card, UPI, NetBanking), PCI-DSS card masking, simulated gateway
//              validations, and maintenance downtime enforcement.
// ============================================================================

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.moviebooking.model.Booking;
import com.moviebooking.model.CardPayment;
import com.moviebooking.model.Customer;
import com.moviebooking.model.NetBankingPayment;
import com.moviebooking.model.Payment;
import com.moviebooking.model.Show;
import com.moviebooking.model.UpiPayment;
import com.moviebooking.repository.BookingRepository;
import com.moviebooking.repository.CustomerRepository;
import com.moviebooking.repository.PaymentRepository;
import com.moviebooking.repository.ShowRepository;

/**
 * PaymentServiceTest
 * 
 * Verifies simulated payment gateway behaviors:
 * 1. Credit/Debit Card payment with strict 16-digit card and 3-digit CVV validation.
 * 2. Strict PCI-DSS compliance: card number is masked (only last 4 digits stored).
 * 3. UPI payment with name@bank format validation.
 * 4. Net Banking payment with recognized bank institutions.
 * 5. Rejection of malformed cards, short CVVs, and invalid UPI IDs.
 * 6. NFR5.2: Rejection of payments during scheduled maintenance downtime.
 */
@SpringBootTest
public class PaymentServiceTest {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private ShowRepository showRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private MaintenanceService maintenanceService;

    @Test
    @DisplayName("FR7 & NFR1 Positive: Process valid Card payment with last-4-digits PCI-DSS masking")
    public void testProcessPayment_Card_Success() {
        Customer customer = customerRepository.findAll().stream().findFirst().orElseThrow();
        Show show = showRepository.findAll().stream().findFirst().orElseThrow();

        // Unique seat to avoid conflict
        String seatNum = "X" + (int)(Math.random() * 900 + 100);

        Map<String, Object> payload = new HashMap<>();
        payload.put("customerId", customer.getId());
        payload.put("showId", show.getId());
        payload.put("seatNumbers", seatNum);
        payload.put("paymentMethod", "CARD");
        payload.put("amount", show.getPricePerSeat());
        payload.put("cardName", customer.getName());
        payload.put("cardNumber", "4532 8901 2345 6789"); // 16 digits
        payload.put("cvv", "123");                       // 3 digits
        payload.put("expiryDate", "12/28");

        Map<String, Object> receipt = paymentService.processPayment(payload);

        assertNotNull(receipt);
        assertEquals(true, receipt.get("success"));
        assertEquals("CARD", receipt.get("paymentMethod"));

        Long paymentId = (Long) receipt.get("paymentId");
        Long bookingId = (Long) receipt.get("bookingId");
        assertNotNull(paymentId);
        assertNotNull(bookingId);

        // Verify Payment in database has status SUCCESS
        Payment payment = paymentRepository.findById(paymentId).orElseThrow();
        assertEquals("SUCCESS", payment.getStatus());
        assertTrue(payment instanceof CardPayment);
        CardPayment cardPayment = (CardPayment) payment;

        // Verify PCI-DSS card masking: full 16 digits MUST NOT be present
        String maskedCard = cardPayment.getCardNumber();
        assertNotNull(maskedCard);
        assertTrue(maskedCard.startsWith("************"));
        assertTrue(maskedCard.endsWith("6789"));
        assertFalse(maskedCard.contains("4532"));

        // Verify Booking in database has status CONFIRMED
        Booking booking = bookingRepository.findById(bookingId).orElseThrow();
        assertEquals("CONFIRMED", booking.getStatus());
    }

    @Test
    @DisplayName("FR7 Positive: Process valid UPI payment with name@bank VPA format")
    public void testProcessPayment_Upi_Success() {
        Customer customer = customerRepository.findAll().stream().findFirst().orElseThrow();
        Show show = showRepository.findAll().stream().findFirst().orElseThrow();

        String seatNum = "Y" + (int)(Math.random() * 900 + 100);

        Map<String, Object> payload = new HashMap<>();
        payload.put("customerId", customer.getId());
        payload.put("showId", show.getId());
        payload.put("seatNumbers", seatNum);
        payload.put("paymentMethod", "UPI");
        payload.put("amount", show.getPricePerSeat());
        payload.put("upiId", "rahul.sharma@oksbi"); // valid name@bank

        Map<String, Object> receipt = paymentService.processPayment(payload);

        assertNotNull(receipt);
        assertEquals(true, receipt.get("success"));
        assertEquals("UPI", receipt.get("paymentMethod"));

        Long paymentId = (Long) receipt.get("paymentId");
        Payment payment = paymentRepository.findById(paymentId).orElseThrow();
        assertEquals("SUCCESS", payment.getStatus());
        assertTrue(payment instanceof UpiPayment);
        assertEquals("rahul.sharma@oksbi", ((UpiPayment) payment).getUpiId());
    }

    @Test
    @DisplayName("FR7 Positive: Process Net Banking payment with selected financial institution")
    public void testProcessPayment_NetBanking_Success() {
        Customer customer = customerRepository.findAll().stream().findFirst().orElseThrow();
        Show show = showRepository.findAll().stream().findFirst().orElseThrow();

        String seatNum = "W" + (int)(Math.random() * 900 + 100);

        Map<String, Object> payload = new HashMap<>();
        payload.put("customerId", customer.getId());
        payload.put("showId", show.getId());
        payload.put("seatNumbers", seatNum);
        payload.put("paymentMethod", "NET_BANKING");
        payload.put("amount", show.getPricePerSeat());
        payload.put("bankName", "State Bank of India");
        payload.put("accountHolderName", customer.getName());

        Map<String, Object> receipt = paymentService.processPayment(payload);

        assertNotNull(receipt);
        assertEquals(true, receipt.get("success"));
        assertEquals("NET_BANKING", receipt.get("paymentMethod"));

        Long paymentId = (Long) receipt.get("paymentId");
        Payment payment = paymentRepository.findById(paymentId).orElseThrow();
        assertEquals("SUCCESS", payment.getStatus());
        assertTrue(payment instanceof NetBankingPayment);
        assertEquals("State Bank of India", ((NetBankingPayment) payment).getBankName());
    }

    @Test
    @DisplayName("FR7 Negative: Reject card payment with invalid 15-digit card number")
    public void testProcessPayment_InvalidCardNumber_ThrowsException() {
        Customer customer = customerRepository.findAll().stream().findFirst().orElseThrow();
        Show show = showRepository.findAll().stream().findFirst().orElseThrow();

        String freeSeat = "V" + (int)(Math.random() * 900 + 100);

        Map<String, Object> payload = new HashMap<>();
        payload.put("customerId", customer.getId());
        payload.put("showId", show.getId());
        payload.put("seatNumbers", freeSeat);
        payload.put("paymentMethod", "CARD");
        payload.put("amount", 250.0);
        payload.put("cardNumber", "123456789012345"); // 15 digits (invalid)
        payload.put("cvv", "123");
        payload.put("expiryDate", "12/28");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            paymentService.processPayment(payload);
        });

        assertTrue(ex.getMessage().contains("exactly 16 numeric digits"),
            "Expected 16-digit card error, got: " + ex.getMessage());
    }

    @Test
    @DisplayName("FR7 Negative: Reject card payment with invalid 2-digit CVV")
    public void testProcessPayment_InvalidCvv_ThrowsException() {
        Customer customer = customerRepository.findAll().stream().findFirst().orElseThrow();
        Show show = showRepository.findAll().stream().findFirst().orElseThrow();

        String freeSeat = "U" + (int)(Math.random() * 900 + 100);

        Map<String, Object> payload = new HashMap<>();
        payload.put("customerId", customer.getId());
        payload.put("showId", show.getId());
        payload.put("seatNumbers", freeSeat);
        payload.put("paymentMethod", "CARD");
        payload.put("amount", 250.0);
        payload.put("cardNumber", "1234567890123456");
        payload.put("cvv", "12"); // 2 digits (invalid)
        payload.put("expiryDate", "12/28");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            paymentService.processPayment(payload);
        });

        assertTrue(ex.getMessage().contains("exactly 3 numeric digits"),
            "Expected 3-digit CVV error, got: " + ex.getMessage());
    }

    @Test
    @DisplayName("FR7 Negative: Reject UPI payment with malformed VPA (missing @)")
    public void testProcessPayment_InvalidUpiFormat_ThrowsException() {
        Customer customer = customerRepository.findAll().stream().findFirst().orElseThrow();
        Show show = showRepository.findAll().stream().findFirst().orElseThrow();

        String freeSeat = "T" + (int)(Math.random() * 900 + 100);

        Map<String, Object> payload = new HashMap<>();
        payload.put("customerId", customer.getId());
        payload.put("showId", show.getId());
        payload.put("seatNumbers", freeSeat);
        payload.put("paymentMethod", "UPI");
        payload.put("amount", 250.0);
        payload.put("upiId", "invalid_upi_no_at_symbol");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            paymentService.processPayment(payload);
        });

        assertTrue(ex.getMessage().contains("name@bank"),
            "Expected name@bank UPI format error, got: " + ex.getMessage());
    }

    @Test
    @DisplayName("NFR5.2 Negative: Reject payment submission during system maintenance downtime")
    public void testProcessPayment_MaintenanceDowntime_ThrowsException() {
        Customer customer = customerRepository.findAll().stream().findFirst().orElseThrow();
        Show show = showRepository.findAll().stream().findFirst().orElseThrow();

        String freeSeat = "S" + (int)(Math.random() * 900 + 100);

        // Enable maintenance downtime
        maintenanceService.setDowntime(true);

        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("customerId", customer.getId());
            payload.put("showId", show.getId());
            payload.put("seatNumbers", freeSeat);
            payload.put("paymentMethod", "UPI");
            payload.put("amount", 250.0);
            payload.put("upiId", "test@oksbi");

            IllegalStateException ex = assertThrows(IllegalStateException.class, () -> {
                paymentService.processPayment(payload);
            });

            assertTrue(ex.getMessage().contains("system maintenance"),
                "Expected maintenance suspension message, got: " + ex.getMessage());
        } finally {
            // Restore normal operational state
            maintenanceService.setDowntime(false);
        }
    }
}
