package com.moviebooking.model;

// ============================================================================
// FR number(s) implemented here: FR9 (Ticket Delivery/Notification via Outbox)
// Description: OutboxMessage entity persisting simulated delivery dispatches
//              for Email, WhatsApp, and SMS channels in the "outbox" database table.
// ============================================================================

/*
 * ============================================================================
 * HOW THE OUTBOX TABLE WORKS (VIVA EXPLANATION):
 * ----------------------------------------------------------------------------
 * 1. THE TRANSACTIONAL OUTBOX PATTERN:
 *    - In enterprise software architecture, the Outbox pattern guarantees that
 *      external communications (emails, SMS, WhatsApp notifications) are logged
 *      reliably in the database alongside business transactions.
 *    - Even when running in a simulated mode without live SMTP/WhatsApp credentials,
 *      every dispatch creates an immutable record in this "outbox" table.
 * 
 * 2. ATTRIBUTES STORED:
 *    - ticketId / ticketNumber: Reference to the cinema admission pass.
 *    - bookingId: Reference to the parent booking.
 *    - channel: The delivery medium ("EMAIL", "WHATSAPP", "SMS").
 *    - recipient: The destination address (e.g. aastha@example.com or +91 9876543210).
 *    - messageContent: The full formatted ticket message body.
 *    - status: "DELIVERED" (or "SENT").
 *    - sentAt: Timestamp when simulated delivery occurred.
 * ============================================================================
 */

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * OutboxMessage
 * 
 * WHAT IT DOES:
 * Represents a logged message dispatch in the "outbox" table for ticket notifications.
 * 
 * WHY IT IS NEEDED:
 * Fulfills FR9 requirement: "save it in an 'outbox' table".
 */
@Entity
@Table(name = "outbox")
public class OutboxMessage {

    // Primary key identifier
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Associated Ticket ID
    private Long ticketId;

    // Associated Ticket Number (e.g. "TKT-1-B1")
    private String ticketNumber;

    // Associated Booking ID
    private Long bookingId;

    // Delivery channel: "EMAIL", "WHATSAPP", "SMS"
    private String channel;

    // Destination address: Email address or phone number
    private String recipient;

    // Full formatted message payload
    @Column(length = 2000)
    private String messageContent;

    // Delivery status: "DELIVERED", "FAILED", "QUEUED"
    private String status;

    // Timestamp of transmission
    private String sentAt;

    public OutboxMessage() {
    }

    public OutboxMessage(Long ticketId, String ticketNumber, Long bookingId,
                         String channel, String recipient, String messageContent,
                         String status, String sentAt) {
        this.ticketId = ticketId;
        this.ticketNumber = ticketNumber;
        this.bookingId = bookingId;
        this.channel = channel;
        this.recipient = recipient;
        this.messageContent = messageContent;
        this.status = status;
        this.sentAt = sentAt;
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

    public Long getTicketId() {
        return ticketId;
    }

    public void setTicketId(Long ticketId) {
        this.ticketId = ticketId;
    }

    public String getTicketNumber() {
        return ticketNumber;
    }

    public void setTicketNumber(String ticketNumber) {
        this.ticketNumber = ticketNumber;
    }

    public Long getBookingId() {
        return bookingId;
    }

    public void setBookingId(Long bookingId) {
        this.bookingId = bookingId;
    }

    public String getChannel() {
        return channel;
    }

    public void setChannel(String channel) {
        this.channel = channel;
    }

    public String getRecipient() {
        return recipient;
    }

    public void setRecipient(String recipient) {
        this.recipient = recipient;
    }

    public String getMessageContent() {
        return messageContent;
    }

    public void setMessageContent(String messageContent) {
        this.messageContent = messageContent;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getSentAt() {
        return sentAt;
    }

    public void setSentAt(String sentAt) {
        this.sentAt = sentAt;
    }
}
