// ============================================================================
// FR number(s) implemented here: FR1 (Registration), FR2 (Login/Authentication)
// Description: Client-side authentication logic. Handles real-time inline validation,
//              form submission to /api/auth/register, and redirects to login.html.
// ============================================================================

/**
 * AuthModule
 * 
 * WHAT IT DOES:
 * Controls the customer registration and login flows.
 * Provides instant inline error messages under form fields on register.html.
 * Submits registration data to the backend REST API: POST /api/auth/register.
 * 
 * WHY IT IS NEEDED:
 * Fulfills Functional Requirement FR1 (New User Registration) and FR2 (Login).
 */
const AuthModule = {

    /**
     * init()
     * WHAT IT DOES: Initializes event listeners once the DOM is loaded.
     * WHY IT IS NEEDED: Entry point called on page ready.
     */
    init: function() {
        console.log(">>> AuthModule: Initialized for FR1 and FR2.");
        this.bindEvents();
    },

    /**
     * bindEvents()
     * WHAT IT DOES: Attaches submit handlers and real-time validation to form inputs.
     * WHY IT IS NEEDED: Enables interactive validation feedback as the user types.
     */
    bindEvents: function() {
        const registerForm = document.getElementById('registerForm');
        const loginForm = document.getElementById('loginForm');

        // Bind registration form events (FR1)
        if (registerForm) {
            this.setupRegistrationValidation(registerForm);
        }

        // Bind login form events (FR2)
        if (loginForm) {
            this.setupLoginHandler(loginForm);
        }
    },

    // ========================================================================
    // FR1: REGISTRATION & INLINE VALIDATION
    // ========================================================================

    /**
     * setupRegistrationValidation()
     * 
     * WHAT IT DOES:
     * 1. Attaches 'input' and 'blur' listeners to each field for instant inline feedback.
     * 2. Attaches 'submit' listener to validate all fields before sending network request.
     * 
     * WHY IT IS NEEDED:
     * Meets FR1 prompt requirement: "inline validation messages, and redirect to login on success."
     */
    setupRegistrationValidation: function(form) {
        const nameInput = document.getElementById('name');
        const emailInput = document.getElementById('email');
        const phoneInput = document.getElementById('phone');
        const addressInput = document.getElementById('address');
        const passwordInput = document.getElementById('password');
        const confirmPasswordInput = document.getElementById('confirmPassword');

        // Validation rule functions
        const validateName = () => {
            const val = nameInput.value.trim();
            if (!val) {
                this.showError(nameInput, 'nameError', 'Full name is required.');
                return false;
            }
            if (val.length < 2) {
                this.showError(nameInput, 'nameError', 'Name must be at least 2 characters.');
                return false;
            }
            this.clearError(nameInput, 'nameError');
            return true;
        };

        const validateEmail = () => {
            const val = emailInput.value.trim();
            const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
            if (!val) {
                this.showError(emailInput, 'emailError', 'Email address is required.');
                return false;
            }
            if (!emailRegex.test(val)) {
                this.showError(emailInput, 'emailError', 'Please enter a valid email (e.g. user@example.com).');
                return false;
            }
            this.clearError(emailInput, 'emailError');
            return true;
        };

        const validatePhone = () => {
            const val = phoneInput.value.trim();
            const phoneRegex = /^[0-9]{10}$/;
            if (!val) {
                this.showError(phoneInput, 'phoneError', 'Phone number is required.');
                return false;
            }
            if (!phoneRegex.test(val)) {
                this.showError(phoneInput, 'phoneError', 'Phone number must contain exactly 10 digits.');
                return false;
            }
            this.clearError(phoneInput, 'phoneError');
            return true;
        };

        const validateAddress = () => {
            const val = addressInput.value.trim();
            if (!val) {
                this.showError(addressInput, 'addressError', 'Address is required for booking confirmations.');
                return false;
            }
            this.clearError(addressInput, 'addressError');
            return true;
        };

        const validatePassword = () => {
            const val = passwordInput.value;
            if (!val) {
                this.showError(passwordInput, 'passwordError', 'Password is required.');
                return false;
            }
            if (val.length < 6) {
                this.showError(passwordInput, 'passwordError', 'Password must be at least 6 characters long.');
                return false;
            }
            this.clearError(passwordInput, 'passwordError');

            // If confirm password already has a value, re-validate it
            if (confirmPasswordInput.value) {
                validateConfirmPassword();
            }
            return true;
        };

        const validateConfirmPassword = () => {
            const pVal = passwordInput.value;
            const cVal = confirmPasswordInput.value;
            if (!cVal) {
                this.showError(confirmPasswordInput, 'confirmPasswordError', 'Please confirm your password.');
                return false;
            }
            if (pVal !== cVal) {
                this.showError(confirmPasswordInput, 'confirmPasswordError', 'Passwords do not match.');
                return false;
            }
            this.clearError(confirmPasswordInput, 'confirmPasswordError');
            return true;
        };

        // Attach real-time input listeners to clear errors as the user types
        nameInput.addEventListener('input', validateName);
        nameInput.addEventListener('blur', validateName);

        emailInput.addEventListener('input', validateEmail);
        emailInput.addEventListener('blur', () => {
            if (validateEmail()) {
                // Check if email is already taken in the background
                this.checkEmailAvailability(emailInput.value.trim(), emailInput);
            }
        });

        phoneInput.addEventListener('input', () => {
            // Strip any non-numeric characters automatically
            phoneInput.value = phoneInput.value.replace(/[^0-9]/g, '');
            validatePhone();
        });
        phoneInput.addEventListener('blur', validatePhone);

        addressInput.addEventListener('input', validateAddress);
        addressInput.addEventListener('blur', validateAddress);

        passwordInput.addEventListener('input', validatePassword);
        passwordInput.addEventListener('blur', validatePassword);

        confirmPasswordInput.addEventListener('input', validateConfirmPassword);
        confirmPasswordInput.addEventListener('blur', validateConfirmPassword);

        // Form Submit Handler
        form.addEventListener('submit', (e) => {
            e.preventDefault();

            // Run validation on all fields
            const isNameValid = validateName();
            const isEmailValid = validateEmail();
            const isPhoneValid = validatePhone();
            const isAddressValid = validateAddress();
            const isPassValid = validatePassword();
            const isConfirmValid = validateConfirmPassword();

            // If any validation failed, focus the first invalid input
            if (!isNameValid) { nameInput.focus(); return; }
            if (!isEmailValid) { emailInput.focus(); return; }
            if (!isPhoneValid) { phoneInput.focus(); return; }
            if (!isAddressValid) { addressInput.focus(); return; }
            if (!isPassValid) { passwordInput.focus(); return; }
            if (!isConfirmValid) { confirmPasswordInput.focus(); return; }

            // All validations passed -> Submit registration data
            this.submitRegistration({
                name: nameInput.value.trim(),
                email: emailInput.value.trim(),
                phoneNumber: phoneInput.value.trim(),
                address: addressInput.value.trim(),
                password: passwordInput.value
            });
        });
    },

    /**
     * submitRegistration()
     * 
     * WHAT IT DOES:
     * Sends the validated user details to POST /api/auth/register.
     * On success: shows success toast, and redirects to login.html.
     * On error: shows inline error on the email field and displays error toast.
     * 
     * WHY IT IS NEEDED:
     * Fulfills FR1 requirements and guides the new user to login.
     */
    submitRegistration: function(userData) {
        const submitBtn = document.getElementById('submitBtn');
        const emailInput = document.getElementById('email');

        // Disable button during network request
        if (submitBtn) {
            submitBtn.disabled = true;
            submitBtn.innerText = 'Creating Account (Hashing password)...';
        }

        // Call backend registration endpoint
        Common.apiCall('/api/auth/register', 'POST', userData)
            .then((data) => {
                if (data.success) {
                    // Show success notification
                    Common.showToast('Registration successful! Redirecting to sign in...', 'success');

                    // Prompt rule: "and redirect to login on success"
                    setTimeout(() => {
                        window.location.href = 'login.html';
                    }, 1200);

                } else {
                    // Re-enable button
                    if (submitBtn) {
                        submitBtn.disabled = false;
                        submitBtn.innerText = 'Complete Registration (FR1)';
                    }

                    // Display error message
                    const msg = data.message || 'Registration failed. Please try again.';
                    Common.showToast(msg, 'error');

                    // If error is about email already registered, highlight email field
                    if (msg.toLowerCase().includes('email') || msg.toLowerCase().includes('already exists')) {
                        this.showError(emailInput, 'emailError', msg);
                        emailInput.focus();
                    }
                }
            })
            .catch((err) => {
                if (submitBtn) {
                    submitBtn.disabled = false;
                    submitBtn.innerText = 'Complete Registration (FR1)';
                }
                Common.showToast(err || 'Server connection error. Please try again.', 'error');
            });
    },

    /**
     * checkEmailAvailability()
     * WHAT IT DOES: Checks /api/auth/check-email?email=... to detect duplicates early.
     * WHY IT IS NEEDED: Gives helpful real-time warning before the user submits the form.
     */
    checkEmailAvailability: function(email, inputElem) {
        if (!email) return;

        Common.apiCall('/api/auth/check-email?email=' + encodeURIComponent(email), 'GET')
            .then((res) => {
                if (res && res.taken) {
                    this.showError(inputElem, 'emailError', 'This email is already registered! Please sign in.');
                }
            })
            .catch(() => {
                // Ignore background check errors
            });
    },

    /**
     * showError()
     * WHAT IT DOES: Displays an inline error message and marks the input field red.
     */
    showError: function(inputElem, errorElementId, message) {
        if (!inputElem) return;
        inputElem.classList.add('is-invalid');
        inputElem.classList.remove('is-valid');

        const errElem = document.getElementById(errorElementId);
        if (errElem) {
            errElem.innerText = message;
            errElem.classList.add('visible');
        }
    },

    /**
     * clearError()
     * WHAT IT DOES: Hides the inline error message and marks the input field valid (green).
     */
    clearError: function(inputElem, errorElementId) {
        if (!inputElem) return;
        inputElem.classList.remove('is-invalid');
        inputElem.classList.add('is-valid');

        const errElem = document.getElementById(errorElementId);
        if (errElem) {
            errElem.innerText = '';
            errElem.classList.remove('visible');
        }
    },

    // ========================================================================
    // FR2: LOGIN HANDLER
    // ========================================================================

    /**
     * setupLoginHandler()
     * 
     * WHAT IT DOES:
     * 1. Validates email and password fields on login.html with inline feedback.
     * 2. Submits credentials to POST /api/auth/login.
     * 3. On success, stores customer details and random UUID session token in localStorage.
     * 4. Updates header to show "Hi, <name>" and Logout button.
     * 5. Redirects to original destination (e.g. booking.html) or index.html.
     * 
     * WHY IT IS NEEDED:
     * Fulfills Functional Requirement FR2 (User Login & Session Storage).
     */
    setupLoginHandler: function(form) {
        const emailInput = document.getElementById('email');
        const passwordInput = document.getElementById('password');
        const submitBtn = document.getElementById('btnLoginSubmit');

        const validateLoginEmail = () => {
            const val = emailInput.value.trim();
            if (!val) {
                this.showError(emailInput, 'loginEmailError', 'Email address is required.');
                return false;
            }
            this.clearError(emailInput, 'loginEmailError');
            return true;
        };

        const validateLoginPassword = () => {
            const val = passwordInput.value;
            if (!val) {
                this.showError(passwordInput, 'loginPasswordError', 'Password is required.');
                return false;
            }
            this.clearError(passwordInput, 'loginPasswordError');
            return true;
        };

        emailInput.addEventListener('input', validateLoginEmail);
        passwordInput.addEventListener('input', validateLoginPassword);

        form.addEventListener('submit', (e) => {
            e.preventDefault();

            const isEmailOk = validateLoginEmail();
            const isPassOk = validateLoginPassword();

            if (!isEmailOk) { emailInput.focus(); return; }
            if (!isPassOk) { passwordInput.focus(); return; }

            const email = emailInput.value.trim();
            const password = passwordInput.value;

            if (submitBtn) {
                submitBtn.disabled = true;
                submitBtn.innerText = 'Signing In (Verifying SHA-256)...';
            }

            // Post credentials to backend authentication endpoint
            Common.apiCall('/api/auth/login', 'POST', { email: email, password: password })
                .then((data) => {
                    if (data.success) {
                        // Prompt rule: "Save token and user in localStorage"
                        Common.setUser(data.customer, data.token);
                        Common.showToast(data.message, 'success');

                        // Prompt rule: redirect back to pending booking screen if redirected
                        const params = new URLSearchParams(window.location.search);
                        const redirectParam = params.get('redirect');
                        const targetUrl = redirectParam ? decodeURIComponent(redirectParam) : 'index.html';

                        setTimeout(() => {
                            window.location.href = targetUrl;
                        }, 700);

                    } else {
                        if (submitBtn) {
                            submitBtn.disabled = false;
                            submitBtn.innerText = 'Sign In (FR2)';
                        }
                        const errMsg = data.message || 'Login failed. Invalid credentials.';
                        this.showError(passwordInput, 'loginPasswordError', errMsg);
                        Common.showToast(errMsg, 'error');
                    }
                })
                .catch((err) => {
                    if (submitBtn) {
                        submitBtn.disabled = false;
                        submitBtn.innerText = 'Sign In (FR2)';
                    }
                    const errMsg = err || 'Invalid email or password. Please try again.';
                    this.showError(passwordInput, 'loginPasswordError', errMsg);
                    Common.showToast(errMsg, 'error');
                });
        });
    }
};

// Initialize AuthModule when DOM content is ready
document.addEventListener('DOMContentLoaded', function() {
    AuthModule.init();
});
