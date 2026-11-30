package com.moviebooking.controller;

// ============================================================================
// FR number(s) implemented here: FR9 (Ticket Delivery/Outbox), FR10 (Ticket Cancellation & Refund)
// Description: TicketController REST API for retrieving ticket details,
//              triggering multi-channel delivery (Email, WhatsApp, SMS),
//              previewing policy refunds, and processing ticket cancellations.
// ============================================================================

/*
 * ============================================================================
 * HOW FR10 WORKS (VIVA EXPLANATION):
 * ----------------------------------------------------------------------------
 * 1. CANCELLATION & REFUND POLICY CONSTANT TABLE:
 *    - > 24 hours before show    : 90% Refund (10% nominal fee)
 *    - 2 to 24 hours before show : 50% Refund (50% fee)
 *    - < 2 hours before show     : 0% Refund (Cancellation Blocked)
 * 
 * 2. PREVIEW BEFORE CONFIRMATION (GET /api/tickets/{id}/cancel/preview):
 *    - The frontend calls this endpoint to calculate the exact refund amount
 *      and hours remaining BEFORE displaying the confirmation modal to the user.
 * 
 * 3. EXECUTE CANCELLATION (POST /api/tickets/{id}/cancel):
 *    - Frees the reserved seats.
 *    - Marks Ticket and Booking status as CANCELLED.
 *    - Creates an audit record in the "refunds" table.
 *    - Returns HTTP 200 with refundAmount and confirmation message.
 * ============================================================================
 */

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.moviebooking.model.Booking;
import com.moviebooking.model.OutboxMessage;
import com.moviebooking.model.RefundRecord;
import com.moviebooking.model.Ticket;
import com.moviebooking.repository.OutboxRepository;
import com.moviebooking.repository.RefundRecordRepository;
import com.moviebooking.repository.TicketRepository;
import com.moviebooking.service.CancellationService;
import com.moviebooking.service.TicketDeliveryService;
import com.moviebooking.service.TicketService;

/**
 * TicketController
 * 
 * WHAT IT DOES:
 * Exposes endpoints for ticket retrieval, delivery notifications, outbox inspection,
 * refund preview calculations, and policy-driven cancellations.
 * 
 * WHY IT IS NEEDED:
 * Fulfills Functional Requirements FR9 and FR10.
 */
@RestController
@RequestMapping("/api/tickets")
@CrossOrigin(origins = "*")
public class TicketController {

    private final TicketService ticketService;
    private final TicketDeliveryService ticketDeliveryService;
    private final CancellationService cancellationService;
    private final TicketRepository ticketRepository;
    private final OutboxRepository outboxRepository;
    private final RefundRecordRepository refundRecordRepository;

    public TicketController(TicketService ticketService,
                            TicketDeliveryService ticketDeliveryService,
                            CancellationService cancellationService,
                            TicketRepository ticketRepository,
                            OutboxRepository outboxRepository,
                            RefundRecordRepository refundRecordRepository) {
        this.ticketService = ticketService;
        this.ticketDeliveryService = ticketDeliveryService;
        this.cancellationService = cancellationService;
        this.ticketRepository = ticketRepository;
        this.outboxRepository = outboxRepository;
        this.refundRecordRepository = refundRecordRepository;
    }

    /**
     * getTicketById()
     * 
     * WHAT IT DOES:
     * Returns ticket details for a given ticket primary key ID.
     * 
     * WHY IT IS NEEDED:
     * Fulfills exact FR9 requirement: "Also GET /api/tickets/{id} returns ticket details."
     * HTTP: GET /api/tickets/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getTicketById(@PathVariable Long id) {
        Ticket ticket = ticketRepository.findById(id).orElse(null);
        if (ticket == null) {
            return ResponseEntity.notFound().build();
        }

        Map<String, Object> response = new HashMap<>();
        response.put("ticketId", ticket.getId());
        response.put("ticketNumber", ticket.getTicketNumber());
        response.put("movieName", ticket.getMovieName());
        response.put("seatNumber", ticket.getSeatNumber());
        response.put("seatNumbers", ticket.getSeatNumbers());
        response.put("timing", ticket.getTiming());
        response.put("price", ticket.getPrice());
        response.put("status", ticket.getStatus());
        response.put("theatreName", ticket.getTheatreName());
        response.put("screenName", ticket.getScreenName());
        response.put("format", ticket.getFormatType());
        response.put("booking", ticket.getBooking());
        response.put("qrPayload", "CINEMAHUB:" + ticket.getTicketNumber() + ":" + ticket.getSeatNumber() + ":" + ticket.getMovieName());

        return ResponseEntity.ok(response);
    }

    /**
     * getBookingTickets()
     * HTTP: GET /api/tickets/booking/{bookingId}
     * WHAT IT DOES: Returns all tickets under a specific booking.
     */
    @GetMapping("/booking/{bookingId}")
    public ResponseEntity<Map<String, Object>> getBookingTickets(@PathVariable Long bookingId) {
        try {
            return ResponseEntity.ok(ticketService.getBookingTickets(bookingId));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * getCustomerBookings()
     * HTTP: GET /api/tickets/customer/{customerId}
     * WHAT IT DOES: Returns all bookings placed by a customer.
     */
    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<Booking>> getCustomerBookings(@PathVariable Long customerId) {
        return ResponseEntity.ok(ticketService.getCustomerBookings(customerId));
    }

    /**
     * sendTicketNotification()
     * 
     * WHAT IT DOES:
     * Sends a ticket pass via EMAIL, WHATSAPP, or SMS.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR9 requirement: "send the ticket via email, WhatsApp, etc."
     * HTTP: POST /api/tickets/{id}/send?channel=EMAIL|WHATSAPP|SMS&recipient=...
     */
    @PostMapping("/{id}/send")
    public ResponseEntity<Map<String, Object>> sendTicketNotification(
            @PathVariable Long id,
            @RequestParam(defaultValue = "EMAIL") String channel,
            @RequestParam(required = false) String recipient) {
        try {
            Ticket ticket = ticketRepository.findById(id).orElse(null);

            if (ticket != null) {
                // Individual Ticket Send
                OutboxMessage outbox = ticketDeliveryService.send(ticket, channel, recipient);
                Map<String, Object> result = new HashMap<>();
                result.put("success", true);
                result.put("channel", outbox.getChannel());
                result.put("recipient", outbox.getRecipient());
                result.put("ticketNumber", ticket.getTicketNumber());
                result.put("message", "Ticket " + ticket.getTicketNumber() + " sent to " + outbox.getRecipient() + " via " + outbox.getChannel() + "!");
                result.put("outboxId", outbox.getId());
                result.put("sentAt", outbox.getSentAt());
                return ResponseEntity.ok(result);
            } else {
                // Booking-level Send (backward compatibility)
                return ResponseEntity.ok(ticketService.sendTicketNotification(id, channel));
            }
        } catch (IllegalArgumentException e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        }
    }

    /**
     * sendBookingNotification()
     * HTTP: POST /api/tickets/booking/{bookingId}/send?channel=...
     * WHAT IT DOES: Dispatches all tickets for a booking across the chosen channel.
     */
    @PostMapping("/booking/{bookingId}/send")
    public ResponseEntity<Map<String, Object>> sendBookingNotification(
            @PathVariable Long bookingId,
            @RequestParam(defaultValue = "EMAIL") String channel) {
        try {
            return ResponseEntity.ok(ticketService.sendTicketNotification(bookingId, channel));
        } catch (IllegalArgumentException e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        }
    }

    /**
     * getOutboxMessages()
     * 
     * WHAT IT DOES:
     * Returns all logged transmissions in the "outbox" table.
     * HTTP: GET /api/tickets/outbox
     */
    @GetMapping("/outbox")
    public ResponseEntity<List<OutboxMessage>> getOutboxMessages() {
        return ResponseEntity.ok(outboxRepository.findAllByOrderByIdDesc());
    }

    /**
     * previewCancellationRefund()
     * 
     * WHAT IT DOES:
     * Calculates the hours until showtime and the exact refund amount BEFORE the user confirms.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR10 requirement: "showing the refund amount BEFORE confirming".
     * HTTP: GET /api/tickets/{id}/cancel/preview
     */
    @GetMapping("/{id}/cancel/preview")
    public ResponseEntity<Map<String, Object>> previewCancellationRefund(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(cancellationService.calculateRefundPreview(id));
        } catch (IllegalArgumentException e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        }
    }

    /**
     * cancelTicket()
     * 
     * WHAT IT DOES:
     * Executes ticket cancellation: frees the seats, marks Ticket and Booking CANCELLED,
     * creates an audit RefundRecord, and returns refund amount and confirmation message.
     * 
     * WHY IT IS NEEDED:
     * Fulfills exact FR10 requirement:
     * "Endpoint: POST /api/tickets/{id}/cancel returning refund amount and message."
     * HTTP: POST /api/tickets/{id}/cancel
     */
    @PostMapping("/{id}/cancel")
    public ResponseEntity<Map<String, Object>> cancelTicket(@PathVariable Long id) {
        try {
            Map<String, Object> result = cancellationService.cancel(id);
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "Unable to process ticket cancellation. Please contact support.");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    /**
     * getRefundRecords()
     * 
     * WHAT IT DOES:
     * Returns list of all processed refunds in the "refunds" table for viva demonstration.
     * HTTP: GET /api/tickets/refunds
     */
    @GetMapping("/refunds")
    public ResponseEntity<List<RefundRecord>> getRefundRecords() {
        return ResponseEntity.ok(refundRecordRepository.findAllByOrderByIdDesc());
    }
}
