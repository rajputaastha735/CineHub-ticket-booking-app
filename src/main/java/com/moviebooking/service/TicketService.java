package com.moviebooking.service;

// ============================================================================
// FR number(s) implemented here: FR9 (Ticket Delivery/Notification), FR10 (Ticket Cancellation & Refund)
// Description: TicketService handling ticket retrieval, multi-channel dispatches (Email/WhatsApp),
//              and cancellation with policy refund calculation.
// ============================================================================

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

import com.moviebooking.model.Booking;
import com.moviebooking.model.OutboxMessage;
import com.moviebooking.model.Payment;
import com.moviebooking.model.Show;
import com.moviebooking.model.Ticket;
import com.moviebooking.repository.BookingRepository;
import com.moviebooking.repository.PaymentRepository;
import com.moviebooking.repository.TicketRepository;

/**
 * TicketService
 * 
 * WHAT IT DOES:
 * Retrieves ticket details, coordinates multi-channel delivery (FR9),
 * and processes ticket cancellations with policy refunds (FR10).
 * 
 * WHY IT IS NEEDED:
 * Fulfills FR9 (Ticket Delivery) and FR10 (Ticket Cancellation & Refund).
 */
@Service
public class TicketService {

    private final BookingRepository bookingRepository;
    private final TicketRepository ticketRepository;
    private final PaymentRepository paymentRepository;
    private final TicketDeliveryService ticketDeliveryService;

    public TicketService(BookingRepository bookingRepository,
                         TicketRepository ticketRepository,
                         PaymentRepository paymentRepository,
                         TicketDeliveryService ticketDeliveryService) {
        this.bookingRepository = bookingRepository;
        this.ticketRepository = ticketRepository;
        this.paymentRepository = paymentRepository;
        this.ticketDeliveryService = ticketDeliveryService;
    }

    public List<Booking> getCustomerBookings(Long customerId) {
        return bookingRepository.findByCustomerIdOrderByIdDesc(customerId);
    }

    public Map<String, Object> getBookingTickets(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId).orElse(null);
        if (booking == null) {
            throw new IllegalArgumentException("Booking not found: " + bookingId);
        }

        List<Ticket> tickets = ticketRepository.findByBookingId(bookingId);
        if (tickets.isEmpty() && booking.getSeatNumbers() != null && !booking.getSeatNumbers().trim().isEmpty()) {
            Show show = booking.getShow();
            String movieName = (show != null && show.getMovie() != null) ? show.getMovie().getMovieName() : "Movie";
            String showTime = show != null ? show.getShowTime() : "10:00 AM";
            double price = show != null ? show.getPricePerSeat() : 220.0;
            String status = "CANCELLED".equalsIgnoreCase(booking.getStatus()) ? "CANCELLED" : "ACTIVE";
            String[] seats = booking.getSeatNumbers().split(",");
            for (String seat : seats) {
                String seatTrimmed = seat.trim().toUpperCase();
                Ticket t = new Ticket(booking, movieName, seatTrimmed, showTime, price, status);
                ticketRepository.save(t);
                tickets.add(t);
            }
        }

        Map<String, Object> response = new HashMap<>();
        response.put("booking", booking);
        response.put("tickets", tickets);
        return response;
    }

    /**
     * sendTicketNotification()
     * 
     * WHAT IT DOES:
     * Dispatches all tickets for a booking using TicketDeliveryService across
     * EMAIL, WHATSAPP, or SMS, persisting records to the outbox table.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR9.
     */
    public Map<String, Object> sendTicketNotification(Long bookingId, String channel) {
        Booking booking = bookingRepository.findById(bookingId).orElse(null);
        if (booking == null) {
            throw new IllegalArgumentException("Booking not found: " + bookingId);
        }

        List<Ticket> tickets = ticketRepository.findByBookingId(bookingId);
        if (tickets.isEmpty()) {
            throw new IllegalArgumentException("No tickets found under booking ID: " + bookingId);
        }

        String recipient = booking.getCustomer() != null ? booking.getCustomer().getEmail() : "customer@cinemahub.com";
        if ("WHATSAPP".equalsIgnoreCase(channel) || "SMS".equalsIgnoreCase(channel)) {
            if (booking.getCustomer() != null && booking.getCustomer().getPhoneNumber() != null) {
                recipient = booking.getCustomer().getPhoneNumber();
            }
        }

        // Deliver each individual admission pass through TicketDeliveryService
        OutboxMessage lastOutbox = null;
        for (Ticket t : tickets) {
            lastOutbox = ticketDeliveryService.send(t, channel, recipient);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("channel", channel.toUpperCase());
        result.put("recipient", recipient);
        result.put("ticketCount", tickets.size());
        result.put("message", tickets.size() + " Ticket pass(es) for booking " + booking.getBookingNumber()
            + " successfully sent to " + recipient + " via " + channel.toUpperCase() + "!");
        if (lastOutbox != null) {
            result.put("outboxId", lastOutbox.getId());
            result.put("sentAt", lastOutbox.getSentAt());
        }

        return result;
    }

    /**
     * cancelBooking()
     * 
     * WHAT IT DOES:
     * Cancels booking, marks tickets CANCELLED, and calculates 90% policy refund.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR10.
     */
    public Map<String, Object> cancelBooking(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId).orElse(null);
        if (booking == null) {
            throw new IllegalArgumentException("Booking not found with ID: " + bookingId);
        }

        if ("CANCELLED".equalsIgnoreCase(booking.getStatus())) {
            throw new IllegalArgumentException("Booking #" + booking.getBookingNumber() + " is already cancelled.");
        }

        // 1. Mark booking CANCELLED
        booking.setStatus("CANCELLED");
        bookingRepository.save(booking);

        // 2. Mark tickets CANCELLED
        List<Ticket> tickets = ticketRepository.findByBookingId(bookingId);
        for (Ticket t : tickets) {
            t.setStatus("CANCELLED");
            ticketRepository.save(t);
        }

        // 3. Calculate 90% policy refund (10% nominal retention fee)
        double totalPaid = booking.getTotalAmount();
        double refundPercentage = 0.90;
        double refundAmount = Math.round((totalPaid * refundPercentage) * 100.0) / 100.0;
        double cancellationFee = Math.round((totalPaid - refundAmount) * 100.0) / 100.0;

        // 4. Update payment record to REFUNDED
        List<Payment> payments = paymentRepository.findByBookingId(bookingId);
        for (Payment p : payments) {
            p.setStatus("REFUNDED");
            paymentRepository.save(p);
        }

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "Booking #" + booking.getBookingNumber() + " cancelled successfully.");
        response.put("bookingId", booking.getId());
        response.put("totalPaid", totalPaid);
        response.put("cancellationFee", cancellationFee);
        response.put("refundAmount", refundAmount);
        response.put("refundStatus", "PROCESSED_TO_ORIGINAL_PAYMENT_METHOD");

        return response;
    }
}
