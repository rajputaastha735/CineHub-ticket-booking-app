package com.moviebooking.util;

// ============================================================================
// FR number(s) implemented here: NFR1 (Security, Privacy, and Access Control)
// Description: Security utility providing HTML sanitization against XSS injection,
//              payment card masking for PCI-DSS compliance, and security policy rules.
// ============================================================================

/*
 * ============================================================================
 * SECURITY ARCHITECTURE & DATA PRIVACY SPECIFICATION (NFR1):
 * ----------------------------------------------------------------------------
 * 1. USER CREDENTIAL PRIVACY (Zero Password Leakage):
 *    - passwordHash:
 *      * Stored strictly as SHA-256 cryptographic hashes in database.
 *      * Excluded from all JSON serialization via @JsonIgnore annotations.
 *      * Customer.toSafeMap() and CustomerResponseDto provide safe projections
 *        containing only public profile fields (id, name, email, phone, address).
 * 
 * 2. PAYMENT CARD PROTECTION (PCI-DSS Strict Compliance):
 *    - Full Card Number:
 *      * Full 16-digit card numbers are NEVER saved in database tables or logs.
 *      * SecurityUtils.maskCardNumber() truncates and masks to ************XXXX.
 *    - CVV Code:
 *      * CVV codes are NEVER stored in database or application logs (stored as "***").
 *      * Excluded from JSON responses via @JsonIgnore.
 * 
 * 3. AUTHENTICATION & ACCESS CONTROL (401 / 403 Enforced):
 *    - In-Memory Session Token Verification (AuthService.validateSessionToken):
 *      * Requests to protected endpoints without a valid session token receive HTTP 401 Unauthorized.
 *    - Booking Ownership Authorization (PaymentController):
 *      * Cross-checks that the authenticated session customer matches the booking owner.
 *      * Attempts to pay for another user's reservation are rejected with HTTP 403 Forbidden.
 * 
 * 4. INPUT SANITIZATION & XSS DEFENSE (HTML Injection Prevention):
 *    - Review Comments (ReviewService):
 *      * User reviews pass through SecurityUtils.sanitizeHtml() before persistence,
 *        neutralizing malicious <script>, <iframe>, and <img onerror> payloads.
 *    - Customer Names & Addresses (AuthService):
 *      * Registration fields are sanitized to block stored XSS attacks in UI displays.
 * ============================================================================
 */

import java.util.regex.Pattern;

/**
 * SecurityUtils
 * 
 * WHAT IT DOES:
 * Centralizes security helper routines: HTML sanitization against XSS attacks,
 * and credit/debit card masking for strict PCI-DSS payment compliance.
 * 
 * WHY IT IS NEEDED:
 * Fulfills Non-Functional Requirement NFR1:
 * "Make sure no API response ever includes passwordHash, and the full card number
 * is never stored or logged. Also add basic input sanitising against HTML injection
 * in the review and name fields. Add a 'Security' comment block listing what protects what."
 */
public class SecurityUtils {

    // Regex to match potential script tags or event handlers
    private static final Pattern SCRIPT_TAG_PATTERN = Pattern.compile("(?i)<script.*?>.*?</script.*?>");

    private SecurityUtils() {
        // Utility class with static methods only
    }

    /**
     * sanitizeHtml()
     * 
     * WHAT IT DOES:
     * Sanitizes user-supplied text strings to prevent Cross-Site Scripting (XSS)
     * and HTML injection attacks by converting dangerous characters into safe HTML entities.
     * 
     * WHY IT IS NEEDED:
     * Fulfills NFR1 prompt requirement:
     * "Also add basic input sanitising against HTML injection in the review and name fields."
     * 
     * @param input Raw user input string
     * @return Sanitized string safe for database persistence and HTML rendering
     */
    public static String sanitizeHtml(String input) {
        if (input == null) {
            return null;
        }

        String sanitized = input.trim();

        // 1. Strip active script tags
        sanitized = SCRIPT_TAG_PATTERN.matcher(sanitized).replaceAll("");

        // 2. Encode HTML reserved characters into standard HTML entity equivalents
        // Note: Replace '&' first to avoid double-encoding entities
        sanitized = sanitized
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#x27;")
                .replace("/", "&#x2F;");

        return sanitized;
    }

    /**
     * maskCardNumber()
     * 
     * WHAT IT DOES:
     * Transforms a 16-digit card number into a masked format displaying only the last 4 digits
     * (e.g. "************6789").
     * 
     * WHY IT IS NEEDED:
     * Fulfills NFR1 prompt requirement:
     * "the full card number is never stored or logged."
     * 
     * @param rawCardNumber Raw card number string (with or without spaces/dashes)
     * @return Masked 16-character string in format ************XXXX
     */
    public static String maskCardNumber(String rawCardNumber) {
        if (rawCardNumber == null) {
            return "************0000";
        }
        String clean = rawCardNumber.replaceAll("[\\s-]", "").trim();
        if (clean.length() >= 4) {
            String lastFour = clean.substring(clean.length() - 4);
            return "************" + lastFour;
        }
        return "************0000";
    }

    /**
     * maskCvv()
     * 
     * WHAT IT DOES:
     * Always returns masked CVV value "***" to guarantee CVVs are never persisted raw.
     */
    public static String maskCvv(String rawCvv) {
        return "***";
    }
}
