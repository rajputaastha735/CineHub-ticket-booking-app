// ============================================================================
// FR number(s) implemented here: FR11 (Preferred Language Selection / i18n)
// Description: LanguageModule providing client-side internationalization (i18n)
//              with a translation dictionary for English, Hindi, and Kannada.
//              Swaps text on elements marked with data-i18n="key", updates header
//              language dropdown, persists user preference in localStorage, and
//              restores it automatically on every page load.
// ============================================================================

/*
 * ============================================================================
 * HOW FR11 (LANGUAGE SELECTION & i18n) WORKS (BEGINNER'S GUIDE / VIVA):
 * ----------------------------------------------------------------------------
 * 1. THE TRANSLATION DICTIONARY:
 *    - We define a simple JavaScript object `translations` where each supported
 *      language code ("en", "hi", "kn") maps to a dictionary of key-value pairs.
 *    - For example:
 *        translations['hi']['btn_book_now'] -> "अभी बुक करें"
 *        translations['kn']['btn_book_now'] -> "ಈಗ ಬುಕ್ ಮಾಡಿ"
 * 
 * 2. THE `data-i18n="key"` ATTRIBUTE:
 *    - Any HTML element that needs translation is decorated with `data-i18n="key"`.
 *      Example: <button data-i18n="btn_book_now">Book Now</button>
 *    - Inputs with placeholder text use `data-i18n-placeholder="key"`.
 *      Example: <input data-i18n-placeholder="search_placeholder">
 * 
 * 3. THE `applyLanguage(lang)` FUNCTION:
 *    - Queries all DOM elements matching `[data-i18n]`.
 *    - Looks up the translation matching the element's key in `translations[lang]`.
 *    - Replaces the element's text immediately without reloading the page.
 *    - Updates `<html lang="...">` and synchronizes the header dropdown.
 * 
 * 4. PERSISTENCE IN BROWSER LOCALSTORAGE:
 *    - The user's selection is saved via `localStorage.setItem('preferred_language', lang)`.
 *    - On every page load, a DOMContentLoaded listener reads `localStorage` and
 *      re-applies the saved language instantly, ensuring consistent language
 *      across all 7 pages of the cinema application.
 * ============================================================================
 */

(function(window, document) {
    'use strict';

    // ------------------------------------------------------------------------
    // 1. Translation Dictionary (English, Hindi, Kannada)
    // ------------------------------------------------------------------------
    const translations = {
        // --------------------------------------------------------------------
        // English (Default Language)
        // --------------------------------------------------------------------
        en: {
            // Navigation Menu
            nav_movies: "Movies",
            nav_bookings: "My Bookings",
            nav_login: "Sign In",
            nav_register: "Register",
            nav_logout: "Logout",
            hi_user: "Hi",

            // Hero Banner & Headings
            hero_badge: "Requirement: FR4 (Search & Browse)",
            hero_title: "Experience Blockbusters on the Big Screen",
            hero_subtitle: "Browse movies by scrolling or search by title or genre with instant live filtering",
            heading_now_showing: "Now Showing in Theatres",
            heading_now_showing_sub: "Scroll to browse all movies or use search above",
            heading_select_showtime: "Select Show Time",
            heading_select_seats: "Select Seats",
            heading_order_summary: "Order Summary",
            heading_my_bookings: "My Bookings",
            heading_cancellation_policy: "Ticket Cancellation Policy",
            heading_login: "Sign In to CinemaHub",
            heading_register: "Create Your Account",
            heading_payment: "Complete Your Payment",
            heading_available_theatres: "Available Theatres & Showtimes",
            heading_customer_reviews: "Audience Reviews & Ratings",

            // Buttons
            btn_book_now: "Book Now",
            btn_search: "Search",
            btn_proceed_payment: "Proceed to Payment",
            btn_pay_securely: "Pay Securely",
            btn_confirm: "Confirm",
            btn_cancel: "Cancel",
            btn_cancel_booking: "Cancel Booking",
            btn_download_ticket: "Download / Print",
            btn_send_email: "Email Ticket",
            btn_send_whatsapp: "WhatsApp Ticket",
            btn_send_sms: "SMS Ticket",
            btn_use_live_location: "Use My Live Location",
            btn_apply_location: "Apply Location",
            btn_back: "Back",
            btn_submit_review: "Submit Review",

            // Seat Selection & Legend (FR5)
            how_many_seats: "How many seats?",
            legend_available: "Available",
            legend_selected: "Selected",
            legend_booked: "Booked",
            screen_this_way: "SCREEN THIS WAY",
            label_selected_seats: "Selected Seats",
            label_total_price: "Total Price",
            seat_unit: "seats",
            heading_refreshments: "Add Refreshments",

            // Payment Form Labels (FR7)
            tab_card: "Credit / Debit Card",
            tab_upi: "UPI (GPay / PhonePe / Paytm)",
            tab_net_banking: "Net Banking",
            label_card_number: "Card Number (16 Digits)",
            label_expiry: "Expiry Date (MM/YY)",
            label_cvv: "CVV (3 Digits)",
            label_name_on_card: "Name on Card",
            label_upi_id: "UPI ID (e.g. yourname@oksbi)",
            label_select_bank: "Select Your Bank",
            label_total_payable: "Total Payable",
            payment_safe_note: "Strict PCI Compliance: Card numbers and CVV are never stored in full.",

            // Cancellation Policy Tiers (FR10)
            policy_tier1_title: "> 24 Hours Before Show",
            policy_tier1_desc: "90% Refund (10% nominal retention fee)",
            policy_tier2_title: "2 to 24 Hours Before Show",
            policy_tier2_desc: "50% Refund (50% standard late fee)",
            policy_tier3_title: "< 2 Hours Before Show",
            policy_tier3_desc: "No cancellation allowed (0% refund)",

            // Tabs in Bookings (FR10)
            tab_upcoming: "Upcoming Screenings",
            tab_cancelled: "Cancelled & Refunded History",
            tab_all_bookings: "All Bookings",

            // Location Modal (FR3)
            modal_location_title: "Choose Cinema Location",
            label_select_area: "Select Bangalore Cinema Area:",
            label_live_gps: "Or Detect Your Nearest Theatre:",

            // Placeholders & Helpers
            search_placeholder: "Search movies by title or genre (e.g. Action, Sci-Fi, Kantara)...",
            popular_genres: "Popular Genres:",
            genre_all: "All",
            label_select_date: "Select Date:",
            label_select_format: "Select Format:",
            footer_rights: "All rights reserved. College SDLC Course Project CSC203B."
        },

        // --------------------------------------------------------------------
        // Hindi (हिंदी)
        // --------------------------------------------------------------------
        hi: {
            // Navigation Menu
            nav_movies: "फ़िल्में",
            nav_bookings: "मेरी बुकिंग्स",
            nav_login: "साइन इन",
            nav_register: "रजिस्टर",
            nav_logout: "लॉगआउट",
            hi_user: "नमस्ते",

            // Hero Banner & Headings
            hero_badge: "आवश्यकता: FR4 (खोजें और ब्राउज़ करें)",
            hero_title: "बड़े पर्दे पर ब्लॉकबस्टर फिल्मों का आनंद लें",
            hero_subtitle: "स्क्रॉल करके फिल्में देखें या शीर्षक अथवा शैली द्वारा तुरंत खोजें",
            heading_now_showing: "सिनेमाघरों में चल रही फ़िल्में",
            heading_now_showing_sub: "सभी फ़िल्में देखने के लिए स्क्रॉल करें या ऊपर खोजें",
            heading_select_showtime: "शो का समय चुनें",
            heading_select_seats: "सीटें चुनें",
            heading_order_summary: "ऑर्डर सारांश",
            heading_my_bookings: "मेरी बुकिंग्स",
            heading_cancellation_policy: "टिकट रद्दीकरण नीति",
            heading_login: "सिनेमाहब में साइन इन करें",
            heading_register: "अपना नया खाता बनाएं",
            heading_payment: "अपना भुगतान पूरा करें",
            heading_available_theatres: "उपलब्ध सिनेमाघर और शो",
            heading_customer_reviews: "दर्शकों की समीक्षाएं और रेटिंग",

            // Buttons
            btn_book_now: "अभी बुक करें",
            btn_search: "खोजें",
            btn_proceed_payment: "भुगतान के लिए आगे बढ़ें",
            btn_pay_securely: "सुरक्षित भुगतान करें",
            btn_confirm: "पुष्टि करें",
            btn_cancel: "रद्द करें",
            btn_cancel_booking: "बुकिंग रद्द करें",
            btn_download_ticket: "डाउनलोड / प्रिंट",
            btn_send_email: "ईमेल टिकट",
            btn_send_whatsapp: "व्हाट्सएप टिकट",
            btn_send_sms: "एसएमएस टिकट",
            btn_use_live_location: "मेरे लाइव स्थान का उपयोग करें",
            btn_apply_location: "स्थान लागू करें",
            btn_back: "वापस",
            btn_submit_review: "समीक्षा सबमिट करें",

            // Seat Selection & Legend (FR5)
            how_many_seats: "कितनी सीटें चाहिए?",
            legend_available: "उपलब्ध",
            legend_selected: "चयनित",
            legend_booked: "बुक की गई",
            screen_this_way: "स्क्रीन इस तरफ है",
            label_selected_seats: "चुनी गई सीटें",
            label_total_price: "कुल मूल्य",
            seat_unit: "सीटें",
            heading_refreshments: "जलपान जोड़ें",

            // Payment Form Labels (FR7)
            tab_card: "क्रेडिट / डेबिट कार्ड",
            tab_upi: "यूपीआई (GPay / PhonePe / Paytm)",
            tab_net_banking: "नेट बैंकिंग",
            label_card_number: "कार्ड नंबर (16 अंक)",
            label_expiry: "समाप्ति तिथि (MM/YY)",
            label_cvv: "सीवीवी (3 अंक)",
            label_name_on_card: "कार्ड पर नाम",
            label_upi_id: "यूपीआई आईडी (उदा. yourname@oksbi)",
            label_select_bank: "अपना बैंक चुनें",
            label_total_payable: "कुल देय राशि",
            payment_safe_note: "कड़ी पीसीआई सुरक्षा: कार्ड नंबर और सीवीवी कभी भी पूर्ण रूप से संग्रहीत नहीं किए जाते।",

            // Cancellation Policy Tiers (FR10)
            policy_tier1_title: "शो से 24 घंटे पहले",
            policy_tier1_desc: "90% रिफंड (10% नाममात्र शुल्क)",
            policy_tier2_title: "शो से 2 से 24 घंटे पहले",
            policy_tier2_desc: "50% रिफंड (50% मानक शुल्क)",
            policy_tier3_title: "शो से 2 घंटे से कम समय",
            policy_tier3_desc: "कोई रद्दीकरण की अनुमति नहीं (0% रिफंड)",

            // Tabs in Bookings (FR10)
            tab_upcoming: "आगामी शो",
            tab_cancelled: "रद्द एवं रिफंड इतिहास",
            tab_all_bookings: "सभी बुकिंग्स",

            // Location Modal (FR3)
            modal_location_title: "सिनेमा स्थान चुनें",
            label_select_area: "बेंगलुरु सिनेमा क्षेत्र चुनें:",
            label_live_gps: "या निकटतम सिनेमाघर का पता लगाएं:",

            // Placeholders & Helpers
            search_placeholder: "शीर्षक या शैली द्वारा खोजें (उदा. एक्शन, कांतारा, जवान)...",
            popular_genres: "लोकप्रिय शैलियाँ:",
            genre_all: "सभी",
            label_select_date: "तारीख चुनें:",
            label_select_format: "प्रारूप चुनें:",
            footer_rights: "सर्वाधिकार सुरक्षित। कॉलेज एसडीएलसी प्रोजेक्ट CSC203B।"
        },

        // --------------------------------------------------------------------
        // Kannada (ಕನ್ನಡ)
        // --------------------------------------------------------------------
        kn: {
            // Navigation Menu
            nav_movies: "ಚಲನಚಿತ್ರಗಳು",
            nav_bookings: "ನನ್ನ ಬುಕಿಂಗ್‌ಗಳು",
            nav_login: "ಸೈನ್ ಇನ್",
            nav_register: "ನೋಂದಣಿ",
            nav_logout: "ಲಾಗ್ ಔಟ್",
            hi_user: "ನಮಸ್ಕಾರ",

            // Hero Banner & Headings
            hero_badge: "ಅಗತ್ಯತೆ: FR4 (ಹುಡುಕಿ ಮತ್ತು ವೀಕ್ಷಿಸಿ)",
            hero_title: "ದೊಡ್ಡ ಪರದೆಯ ಮೇಲೆ ಬ್ಲಾಕ್‌ಬಸ್ಟರ್ ಚಲನಚಿತ್ರಗಳನ್ನು ಅನುಭವಿಸಿ",
            hero_subtitle: "ಸ್ಕ್ರಾಲ್ ಮಾಡುವ ಮೂಲಕ ಚಲನಚಿತ್ರಗಳನ್ನು ಅನ್ವೇಷಿಸಿ ಅಥವಾ ಶೀರ್ಷಿಕೆ/ಪ್ರಕಾರದ ಮೂಲಕ ತಕ್ಷಣ ಹುಡುಕಿ",
            heading_now_showing: "ಚಿತ್ರಮಂದಿರಗಳಲ್ಲಿ ಪ್ರದರ್ಶನಗೊಳ್ಳುತ್ತಿದೆ",
            heading_now_showing_sub: "ಎಲ್ಲಾ ಚಲನಚಿತ್ರಗಳನ್ನು ನೋಡಲು ಸ್ಕ್ರಾಲ್ ಮಾಡಿ ಅಥವಾ ಮೇಲೆ ಹುಡುಕಿ",
            heading_select_showtime: "ಪ್ರದರ್ಶನ ಸಮಯ ಆಯ್ಕೆಮಾಡಿ",
            heading_select_seats: "ಆಸನಗಳನ್ನು ಆಯ್ಕೆಮಾಡಿ",
            heading_order_summary: "ಆರ್ಡರ್ ಸಾರಾಂಶ",
            heading_my_bookings: "ನನ್ನ ಬುಕಿಂಗ್‌ಗಳು",
            heading_cancellation_policy: "ಟಿಕೆಟ್ ರದ್ದತಿ ನೀತಿ",
            heading_login: "ಸಿನಿಮಾಹಬ್‌ಗೆ ಸೈನ್ ಇನ್ ಮಾಡಿ",
            heading_register: "ನಿಮ್ಮ ಹೊಸ ಖಾತೆಯನ್ನು ರಚಿಸಿ",
            heading_payment: "ನಿಮ್ಮ ಪಾವತಿಯನ್ನು ಪೂರ್ಣಗೊಳಿಸಿ",
            heading_available_theatres: "ಲಭ್ಯವಿರುವ ಚಿತ್ರಮಂದಿರಗಳು ಮತ್ತು ಪ್ರದರ್ಶನಗಳು",
            heading_customer_reviews: "ವೀಕ್ಷಕರ ವಿಮರ್ಶೆಗಳು ಮತ್ತು ರೇಟಿಂಗ್‌ಗಳು",

            // Buttons
            btn_book_now: "ಈಗ ಬುಕ್ ಮಾಡಿ",
            btn_search: "ಹುಡುಕಿ",
            btn_proceed_payment: "ಪಾವತಿಗೆ ಮುಂದುವರಿಯಿರಿ",
            btn_pay_securely: "ಸುರಕ್ಷಿತವಾಗಿ ಪಾವತಿಸಿ",
            btn_confirm: "ಖಚಿತಪಡಿಸಿ",
            btn_cancel: "ರದ್ದುಮಾಡಿ",
            btn_cancel_booking: "ಬುಕಿಂಗ್ ರದ್ದುಮಾಡಿ",
            btn_download_ticket: "ಡೌನ್‌ಲೋಡ್ / ಮುದ್ರಿಸಿ",
            btn_send_email: "ಇಮೇಲ್ ಟಿಕೆಟ್",
            btn_send_whatsapp: "ವಾಟ್ಸಾಪ್ ಟಿಕೆಟ್",
            btn_send_sms: "ಎಸ್ಎಂಎಸ್ ಟಿಕೆಟ್",
            btn_use_live_location: "ನನ್ನ ಲೈವ್ ಸ್ಥಳವನ್ನು ಬಳಸಿ",
            btn_apply_location: "ಸ್ಥಳವನ್ನು ಅನ್ವಯಿಸಿ",
            btn_back: "ಹಿಂದೆ",
            btn_submit_review: "ವಿಮರ್ಶೆ ಸಲ್ಲಿಸಿ",

            // Seat Selection & Legend (FR5)
            how_many_seats: "ಎಷ್ಟು ಆಸನಗಳು ಬೇಕು?",
            legend_available: "ಲಭ್ಯವಿದೆ",
            legend_selected: "ಆಯ್ಕೆಮಾಡಲಾಗಿದೆ",
            legend_booked: "ಬುಕ್ ಮಾಡಲಾಗಿದೆ",
            screen_this_way: "ಪರದೆ ಈ ಕಡೆ ಇದೆ",
            label_selected_seats: "ಆಯ್ಕೆಮಾಡಿದ ಆಸನಗಳು",
            label_total_price: "ಒಟ್ಟು ಬೆಲೆ",
            seat_unit: "ಆಸನಗಳು",
            heading_refreshments: "ಉಪಾಹಾರಗಳನ್ನು ಸೇರಿಸಿ",

            // Payment Form Labels (FR7)
            tab_card: "ಕ್ರೆಡಿಟ್ / ಡೆಬಿಟ್ ಕಾರ್ಡ್",
            tab_upi: "ಯುಪಿಐ (GPay / PhonePe / Paytm)",
            tab_net_banking: "ನೆಟ್ ಬ್ಯಾಂಕಿಂಗ್",
            label_card_number: "ಕಾರ್ಡ್ ಸಂಖ್ಯೆ (16 ಅಂಕಿಗಳು)",
            label_expiry: "ಮುಕ್ತಾಯ ದಿನಾಂಕ (MM/YY)",
            label_cvv: "ಸಿವಿವಿ (3 ಅಂಕಿಗಳು)",
            label_name_on_card: "ಕಾರ್ಡ್‌ನಲ್ಲಿರುವ ಹೆಸರು",
            label_upi_id: "ಯುಪಿಐ ಐಡಿ (ಉದಾ. yourname@oksbi)",
            label_select_bank: "ನಿಮ್ಮ ಬ್ಯಾಂಕ್ ಆಯ್ಕೆಮಾಡಿ",
            label_total_payable: "ಒಟ್ಟು ಪಾವತಿಸಬೇಕಾದ ಮೊತ್ತ",
            payment_safe_note: "ಕಟ್ಟುನಿಟ್ಟಿನ ಪಿಸಿಐ ನಿಯಮಾವಳಿ: ಕಾರ್ಡ್ ಸಂಖ್ಯೆ ಮತ್ತು ಸಿವಿವಿಯನ್ನು ಎಂದಿಗೂ ಪೂರ್ಣವಾಗಿ ಉಳಿಸಲಾಗುವುದಿಲ್ಲ.",

            // Cancellation Policy Tiers (FR10)
            policy_tier1_title: "ಪ್ರದರ್ಶನಕ್ಕೆ 24 ಗಂಟೆಗಳ ಮೊದಲು",
            policy_tier1_desc: "90% ಮರುಪಾವತಿ (10% ಸಾಮಾನ್ಯ ಶುಲ್ಕ)",
            policy_tier2_title: "ಪ್ರದರ್ಶನಕ್ಕೆ 2 ರಿಂದ 24 ಗಂಟೆಗಳ ಮೊದಲು",
            policy_tier2_desc: "50% ಮರುಪಾವತಿ (50% ತಡವಾದ ಶುಲ್ಕ)",
            policy_tier3_title: "ಪ್ರದರ್ಶನಕ್ಕೆ 2 ಗಂಟೆಗಿಂತ ಕಡಿಮೆ ಸಮಯ",
            policy_tier3_desc: "ಯಾವುದೇ ರದ್ದತಿ ಅನುಮತಿಸಲಾಗುವುದಿಲ್ಲ (0% ಮರುಪಾವತಿ)",

            // Tabs in Bookings (FR10)
            tab_upcoming: "ಮುಂಬರುವ ಪ್ರದರ್ಶನಗಳು",
            tab_cancelled: "ರದ್ದುಮಾಡಲಾದ ಮತ್ತು ಮರುಪಾವತಿಸಿದ ಇತಿಹಾಸ",
            tab_all_bookings: "ಎಲ್ಲಾ ಬುಕಿಂಗ್‌ಗಳು",

            // Location Modal (FR3)
            modal_location_title: "ಚಿತ್ರಮಂದಿರ ಸ್ಥಳ ಆಯ್ಕೆಮಾಡಿ",
            label_select_area: "ಬೆಂಗಳೂರು ಚಿತ್ರಮಂದಿರ ಪ್ರದೇಶವನ್ನು ಆಯ್ಕೆಮಾಡಿ:",
            label_live_gps: "ಅಥವಾ ನಿಮ್ಮ ಹತ್ತಿರದ ಚಿತ್ರಮಂದಿರವನ್ನು ಪತ್ತೆಹಚ್ಚಿ:",

            // Placeholders & Helpers
            search_placeholder: "ಶೀರ್ಷಿಕೆ ಅಥವಾ ಪ್ರಕಾರದ ಮೂಲಕ ಹುಡುಕಿ (ಉದಾ. ಆಕ್ಷನ್, ಕಾಂತಾರ)...",
            popular_genres: "ಜನಪ್ರಿಯ ಪ್ರಕಾರಗಳು:",
            genre_all: "ಎಲ್ಲಾ",
            label_select_date: "ದಿನಾಂಕ ಆಯ್ಕೆಮಾಡಿ:",
            label_select_format: "ಸ್ವರೂಪ ಆಯ್ಕೆಮಾಡಿ:",
            footer_rights: "ಎಲ್ಲಾ ಹಕ್ಕುಗಳನ್ನು ಕಾಯ್ದಿರಿಸಲಾಗಿದೆ. ಕಾಲೇಜು SDLC ಕೋರ್ಸ್ ಯೋಜನೆ CSC203B."
        }
    };

    // ------------------------------------------------------------------------
    // 2. Language Module Core Implementation
    // ------------------------------------------------------------------------
    const LanguageModule = {

        translations: translations,

        /**
         * getCurrentLanguage()
         * WHAT IT DOES: Retrieves saved language preference from localStorage.
         * WHY IT IS NEEDED: Defaults to 'en' (English) if no choice has been saved yet.
         * 
         * @return {string} Language code ('en', 'hi', or 'kn')
         */
        getCurrentLanguage: function() {
            let lang = localStorage.getItem('preferred_language');
            if (!lang) {
                // Check legacy key if present
                const legacy = localStorage.getItem('selectedLanguage');
                if (legacy === 'Hindi' || legacy === 'hi') lang = 'hi';
                else if (legacy === 'Kannada' || legacy === 'kn') lang = 'kn';
                else lang = 'en';
            }
            if (!translations[lang]) {
                lang = 'en';
            }
            return lang;
        },

        /**
         * setLanguage()
         * WHAT IT DOES: Saves choice in localStorage and triggers applyLanguage().
         * 
         * @param {string} lang Language code ('en', 'hi', or 'kn')
         */
        setLanguage: function(lang) {
            if (!translations[lang]) {
                console.warn("[FR11] Unsupported language: " + lang + ". Falling back to 'en'.");
                lang = 'en';
            }
            localStorage.setItem('preferred_language', lang);
            localStorage.setItem('selectedLanguage', lang); // For backward compatibility
            this.applyLanguage(lang);
        },

        /**
         * translate()
         * WHAT IT DOES: Returns translated text for a specific key in the current or chosen language.
         * 
         * @param {string} key Dictionary key
         * @param {string} [lang] Optional language code
         * @return {string} Translated string or original key if missing
         */
        translate: function(key, lang) {
            lang = lang || this.getCurrentLanguage();
            const dict = translations[lang] || translations.en;
            if (dict && dict[key] !== undefined) {
                return dict[key];
            }
            // Fallback to English dictionary
            if (translations.en && translations.en[key] !== undefined) {
                return translations.en[key];
            }
            return key;
        },

        /**
         * applyLanguage()
         * WHAT IT DOES:
         * 1. Finds all elements with data-i18n and swaps their text.
         * 2. Finds all inputs with data-i18n-placeholder and swaps their placeholder.
         * 3. Updates document.documentElement.lang attribute.
         * 4. Synchronizes header dropdown selection.
         * 5. Dispatches 'languageChanged' custom event for dynamic components.
         * 
         * WHY IT IS NEEDED:
         * Core FR11 requirement:
         * "Elements use a data-i18n="key" attribute; a function applyLanguage() swaps their text.
         *  Save the choice in localStorage and apply it on every page load."
         * 
         * @param {string} [lang] Language code to apply
         */
        applyLanguage: function(lang) {
            lang = lang || this.getCurrentLanguage();
            if (!translations[lang]) {
                lang = 'en';
            }

            // Step 1: Update document language attribute for accessibility
            document.documentElement.lang = lang;

            // Step 2: Swap text for all elements with data-i18n attribute
            const elements = document.querySelectorAll('[data-i18n]');
            elements.forEach(function(el) {
                const key = el.getAttribute('data-i18n');
                if (!key) return;

                const translated = LanguageModule.translate(key, lang);

                // Preserve any leading/trailing icon elements if element has special structure
                const icon = el.querySelector('.i18n-icon');
                if (icon) {
                    el.childNodes.forEach(function(node) {
                        if (node.nodeType === Node.TEXT_NODE && node.textContent.trim().length > 0) {
                            node.textContent = ' ' + translated + ' ';
                        }
                    });
                } else {
                    el.textContent = translated;
                }
            });

            // Step 3: Swap placeholders for inputs with data-i18n-placeholder
            const placeholderElements = document.querySelectorAll('[data-i18n-placeholder]');
            placeholderElements.forEach(function(el) {
                const key = el.getAttribute('data-i18n-placeholder');
                if (key) {
                    el.placeholder = LanguageModule.translate(key, lang);
                }
            });

            // Step 4: Synchronize header language dropdown
            const headerSelect = document.getElementById('headerLangSelect') || 
                                 document.getElementById('headerLanguageSelect') ||
                                 document.querySelector('.language-picker');
            if (headerSelect && headerSelect.value !== lang) {
                headerSelect.value = lang;
            }

            // Step 5: Save preference
            localStorage.setItem('preferred_language', lang);
            localStorage.setItem('selectedLanguage', lang);

            // Step 6: Dispatch event for dynamic modules (seats, movie cards, etc.)
            window.dispatchEvent(new CustomEvent('languageChanged', {
                detail: {
                    language: lang,
                    dictionary: translations[lang]
                }
            }));
        },

        /**
         * syncWithBackend()
         * WHAT IT DOES: Fetches GET /api/languages to verify supported languages from the backend.
         * WHY IT IS NEEDED: Fulfills backend endpoint connectivity (Rule 4 & FR11).
         */
        syncWithBackend: function() {
            if (window.Common && window.Common.apiCall) {
                window.Common.apiCall('/api/languages')
                    .then(function(languages) {
                        // Backend confirms active languages
                        console.log("[FR11] Backend supported languages loaded:", languages);
                    })
                    .catch(function(err) {
                        // Silent fallback - client-side translations remain fully functional offline
                        console.debug("[FR11] Language API sync note:", err);
                    });
            }
        }
    };

    // ------------------------------------------------------------------------
    // 3. Global Expose & DOMContentLoaded Hook
    // ------------------------------------------------------------------------
    // Expose standalone applyLanguage() as requested by prompt
    window.applyLanguage = function(lang) {
        LanguageModule.setLanguage(lang);
    };

    window.LanguageModule = LanguageModule;

    // Apply saved language automatically on page load
    document.addEventListener('DOMContentLoaded', function() {
        // Apply immediately
        LanguageModule.applyLanguage();

        // Connect dropdown change listener if present in DOM
        const headerSelect = document.getElementById('headerLangSelect') || 
                             document.getElementById('headerLanguageSelect') ||
                             document.querySelector('.language-picker');
        if (headerSelect) {
            headerSelect.value = LanguageModule.getCurrentLanguage();
            headerSelect.addEventListener('change', function(e) {
                LanguageModule.setLanguage(e.target.value);
            });
        }

        // Verify with backend
        LanguageModule.syncWithBackend();
    });

})(window, document);
