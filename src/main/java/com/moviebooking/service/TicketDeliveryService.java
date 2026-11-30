package com.moviebooking.service;

// ============================================================================
// FR number(s) implemented here: FR9 (Ticket Delivery/Notification via Outbox)
// Description: TicketDeliveryService simulating ticket dispatches via EMAIL,
//              WHATSAPP, and SMS, logging transmissions to the "outbox" table,
//              and documenting live external API integration points.
// ============================================================================

/*
 * ============================================================================
 * HOW FR9 & SIMULATED DELIVERY WORK (VIVA EXPLANATION):
 * ----------------------------------------------------------------------------
 * 1. MULTI-CHANNEL TICKET TRANSMISSION (EMAIL, WHATSAPP, SMS):
 *    - Fulfills the requirement: "send the ticket via email, WhatsApp, etc."
 *    - The user can select their preferred delivery medium on the ticket screen.
 *    - The service receives the Ticket entity and channel, formats a cinema admission
 *      pass, and handles delivery.
 * 
 * 2. SIMULATED DELIVERY EXECUTION:
 *    - Rather than requiring paid third-party SMS/WhatsApp API keys or hardcoded SMTP
 *      credentials during college evaluations, delivery is safely SIMULATED:
 *      (a) Formatted output: Prints a high-visibility, human-readable terminal
 *          border message directly to System.out.
 *      (b) Persistent Outbox: Inserts a new record into the database table "outbox"
 *          recording channel, recipient, message body, status="DELIVERED", and timestamp.
 * 
 * 3. REAL PRODUCTION INTEGRATION ARCHITECTURE (CODE COMMENTS):
 *    - The service contains explicit architecture notes explaining where and how
 *      Spring's JavaMailSender and Meta's WhatsApp Cloud API connect in production.
 * ============================================================================
 */

import java.text.SimpleDateFormat;
import java.util.Date;
import org.springframework.stereotype.Service;

import com.moviebooking.model.Booking;
import com.moviebooking.model.OutboxMessage;
import com.moviebooking.model.Ticket;
import com.moviebooking.repository.OutboxRepository;

/**
 * TicketDeliveryService
 * 
 * WHAT IT DOES:
 * Simulates sending cinema admission tickets via EMAIL, WHATSAPP, or SMS.
 * Logs dispatches to the database "outbox" table and prints formatted passes to the console.
 * 
 * WHY IT IS NEEDED:
 * Fulfills Functional Requirement FR9:
 * "Backend: TicketDeliveryService with a method send(ticket, channel) for EMAIL,
 * WHATSAPP, SMS. SIMULATE delivery: print a nicely formatted message to the
 * console and save it in an 'outbox' table, and note in comments where a real
 * JavaMail or WhatsApp API would plug in."
 */
@Service
public class TicketDeliveryService {

    private final OutboxRepository outboxRepository;

    public TicketDeliveryService(OutboxRepository outboxRepository) {
        this.outboxRepository = outboxRepository;
    }

    /**
     * send(Ticket ticket, String channel)
     * 
     * WHAT IT DOES:
     * Overloaded method fulfilling exact prompt signature: send(ticket, channel).
     * Extracts default recipient from customer profile and delegates to full sender.
     * 
     * @param ticket The Ticket entity being dispatched
     * @param channel Transmission medium: "EMAIL", "WHATSAPP", or "SMS"
     * @return OutboxMessage record saved to the "outbox" table
     */
    public OutboxMessage send(Ticket ticket, String channel) {
        return send(ticket, channel, null);
    }

    /**
     * send(Ticket ticket, String channel, String customRecipient)
     * 
     * WHAT IT DOES:
     * 1. Resolves recipient destination (email address or mobile phone).
     * 2. Builds a formatted cinema admission message.
     * 3. Prints formatted message to terminal console.
     * 4. Persists the record to the "outbox" table.
     * 5. Outlines live JavaMail / WhatsApp API invocation points.
     * 
     * @param ticket The Ticket entity being dispatched
     * @param channel Transmission medium ("EMAIL", "WHATSAPP", "SMS")
     * @param customRecipient Optional custom recipient override (e.g. forward to friend)
     * @return Saved OutboxMessage entity
     */
    public OutboxMessage send(Ticket ticket, String channel, String customRecipient) {
        if (ticket == null) {
            throw new IllegalArgumentException("Cannot send null ticket pass.");
        }

        String validChannel = (channel != null && !channel.trim().isEmpty()) ? channel.trim().toUpperCase() : "EMAIL";
        if (!"EMAIL".equals(validChannel) && !"WHATSAPP".equals(validChannel) && !"SMS".equals(validChannel)) {
            validChannel = "EMAIL";
        }

        Booking booking = ticket.getBooking();
        String customerName = "CinemaHub Guest";
        String defaultEmail = "guest@cinemahub.com";
        String defaultPhone = "+91 9876543210";

        if (booking != null && booking.getCustomer() != null) {
            if (booking.getCustomer().getName() != null) {
                customerName = booking.getCustomer().getName();
            }
            if (booking.getCustomer().getEmail() != null) {
                defaultEmail = booking.getCustomer().getEmail();
            }
            if (booking.getCustomer().getPhoneNumber() != null) {
                defaultPhone = booking.getCustomer().getPhoneNumber();
            }
        }

        // Determine destination address based on channel
        String recipient;
        if (customRecipient != null && !customRecipient.trim().isEmpty()) {
            recipient = customRecipient.trim();
        } else if ("EMAIL".equals(validChannel)) {
            recipient = defaultEmail;
        } else {
            recipient = defaultPhone;
        }

        String now = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
        String movieName = ticket.getMovieName() != null ? ticket.getMovieName() : "Movie Feature";
        String seatNumber = ticket.getSeatNumber() != null ? ticket.getSeatNumber() : "General";
        String timing = ticket.getTiming() != null ? ticket.getTiming() : "Standard Show";
        String ticketNumber = ticket.getTicketNumber() != null ? ticket.getTicketNumber() : ("TKT-" + ticket.getId());
        String bookingNumber = (booking != null && booking.getBookingNumber() != null) ? booking.getBookingNumber() : "BK-N/A";
        String theatreName = ticket.getTheatreName();
        String screenName = ticket.getScreenName();
        String format = ticket.getFormatType();
        double price = ticket.getPrice();

        // --------------------------------------------------------------------
        // Step 1: Format Cinema Admission Message
        // --------------------------------------------------------------------
        StringBuilder sb = new StringBuilder();
        sb.append("🎟️ [CINEMAHUB ADMISSION PASS - ").append(validChannel).append("]\n");
        sb.append("------------------------------------------------------------\n");
        sb.append("Dear ").append(customerName).append(", here is your digital ticket!\n");
        sb.append("Film Title       : ").append(movieName).append(" (").append(format).append(")\n");
        sb.append("Cinema Theatre   : ").append(theatreName).append(" (").append(screenName).append(")\n");
        sb.append("Screening Timing : ").append(timing).append("\n");
        sb.append("Seat Reserved    : ").append(seatNumber).append("\n");
        sb.append("Ticket Barcode   : ").append(ticketNumber).append("\n");
        sb.append("Booking Reference: ").append(bookingNumber).append("\n");
        sb.append("Admission Price  : Rs. ").append(price).append("\n");
        sb.append("Status           : CONFIRMED - ACTIVE\n");
        sb.append("Gate Instructions: Show this pass or scanned QR code at the turnstile.\n");
        sb.append("------------------------------------------------------------");

        String messageBody = sb.toString();

        // --------------------------------------------------------------------
        // Step 2: Print Nicely Formatted Message to Console (Simulated Delivery)
        // --------------------------------------------------------------------
        System.out.println();
        System.out.println("================================================================================");
        System.out.println(">>> [FR9 SIMULATED TICKET DISPATCH] Channel: " + validChannel);
        System.out.println(">>> Recipient: " + recipient);
        System.out.println(">>> Timestamp: " + now);
        System.out.println("--------------------------------------------------------------------------------");
        System.out.println(messageBody);
        System.out.println("================================================================================");
        System.out.println();

        // --------------------------------------------------------------------
        // Step 3: Production Integration Architecture Notes (Where real APIs plug in)
        // --------------------------------------------------------------------
        /*
         * ====================================================================
         * 1. REAL JAVAMAIL API INTEGRATION POINT (EMAIL):
         * --------------------------------------------------------------------
         * In a production deployment with an active SMTP server (e.g., Gmail, AWS SES, SendGrid):
         * 
         *   // Dependency: org.springframework.boot:spring-boot-starter-mail
         *   // Autowired bean:
         *   // @Autowired private JavaMailSender mailSender;
         *   
         *   MimeMessage mimeMessage = mailSender.createMimeMessage();
         *   MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
         *   helper.setTo(recipient);
         *   helper.setSubject("Your CinemaHub Movie Tickets - " + movieName);
         *   helper.setText("<html><body>" + htmlBody + "</body></html>", true);
         *   // Attach PDF Ticket:
         *   // helper.addAttachment("Ticket-" + ticketNumber + ".pdf", new ByteArrayResource(pdfBytes));
         *   mailSender.send(mimeMessage);
         * 
         * ====================================================================
         * 2. REAL WHATSAPP BUSINESS CLOUD API INTEGRATION POINT (WHATSAPP):
         * --------------------------------------------------------------------
         * Meta provides the official WhatsApp Business On-Premises & Cloud REST API:
         * 
         *   // Endpoint: POST https://graph.facebook.com/v18.0/{phone_number_id}/messages
         *   // Headers : Authorization: Bearer {WHATSAPP_SYSTEM_USER_ACCESS_TOKEN}
         *   //           Content-Type: application/json
         *   
         *   String payload = """
         *   {
         *     "messaging_product": "whatsapp",
         *     "to": "%s",
         *     "type": "template",
         *     "template": {
         *       "name": "ticket_booking_confirmation",
         *       "language": { "code": "en_US" },
         *       "components": [
         *         { "type": "body", "parameters": [{ "type": "text", "text": "%s" }] }
         *       ]
         *     }
         *   }
         *   """.formatted(recipient, movieName);
         *   
         *   // Or via Twilio WhatsApp SDK:
         *   // com.twilio.rest.api.v2010.account.Message.creator(
         *   //     new com.twilio.type.PhoneNumber("whatsapp:" + recipient),
         *   //     new com.twilio.type.PhoneNumber("whatsapp:" + TWILIO_NUMBER),
         *   //     messageBody
         *   // ).create();
         * 
         * ====================================================================
         * 3. REAL SMS GATEWAY INTEGRATION POINT (SMS):
         * --------------------------------------------------------------------
         * In India, telecom regulations (TRAI DLT) require templates:
         * 
         *   // Using Fast2SMS / Twilio / MSG91 HTTP REST client:
         *   // restTemplate.postForEntity("https://www.fast2sms.com/dev/bulkV2", request, String.class);
         * ====================================================================
         */

        // --------------------------------------------------------------------
        // Step 4: Persist Dispatch Record to the "outbox" Database Table
        // --------------------------------------------------------------------
        Long bookingId = booking != null ? booking.getId() : 0L;
        OutboxMessage outbox = new OutboxMessage(
            ticket.getId(),
            ticketNumber,
            bookingId,
            validChannel,
            recipient,
            messageBody,
            "DELIVERED",
            now
        );

        return outboxRepository.save(outbox);
    }
}
