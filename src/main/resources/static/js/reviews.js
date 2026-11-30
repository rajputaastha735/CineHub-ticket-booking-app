// ============================================================================
// FR number(s) implemented here: FR12 (Movie Ratings & Reviews)
// Description: ReviewsModule managing interactive 5-star rating widget, 300-char
//              review textbox, duplicate submission checks, verified attendee badges,
//              and live movie average rating updates.
// ============================================================================

/*
 * ============================================================================
 * HOW FR12 (RATINGS & REVIEWS) WORKS (BEGINNER'S GUIDE / VIVA):
 * ----------------------------------------------------------------------------
 * 1. CLICKABLE 5-STAR WIDGET:
 *    - Uses 5 interactive star icons (★). When hovered, stars 1 through N glow gold.
 *    - When clicked, sets the rating (1 to 5) and displays descriptive feedback
 *      (e.g., "5 / 5 - Masterpiece!", "4 / 5 - Very Good", etc.).
 * 
 * 2. 300-CHARACTER TEXTBOX & LIVE COUNTER:
 *    - The review comment textarea has a strict maxlength="300" attribute.
 *    - An input listener dynamically updates a character counter ("X / 300 characters")
 *      and turns red if the user approaches the limit.
 * 
 * 3. LOGGED-IN USERS ONLY & ONE REVIEW PER MOVIE:
 *    - Common.getUser() checks if the customer is signed in. If not, a friendly
 *      sign-in prompt is displayed.
 *    - Backend GET /api/reviews/eligibility checks if the user has already reviewed
 *      this movie. If so, duplicate submissions are prevented.
 * 
 * 4. OPTIONAL VERIFIED ATTENDEE BADGE:
 *    - If the customer has a confirmed booking for this movie in the database,
 *      a green "✓ Verified Attendee" badge is rendered alongside their review.
 * 
 * 5. DYNAMIC AVERAGE RATING UPDATE:
 *    - On review submission, MovieService recalculates the movie's average score.
 *    - The frontend immediately updates the rating badge on the movie page without
 *      requiring a page reload.
 * ============================================================================
 */

const ReviewsModule = {

    currentMovieId: null,
    selectedRating: 5,
    ratingDescriptions: {
        1: "1 / 5 - Poor",
        2: "2 / 5 - Fair",
        3: "3 / 5 - Good",
        4: "4 / 5 - Very Good",
        5: "5 / 5 - Masterpiece!"
    },

    /**
     * init()
     * WHAT IT DOES: Initializes the reviews module for the given movie ID.
     * 
     * @param {number|string} movieId Primary key of the movie
     */
    init: function(movieId) {
        this.currentMovieId = movieId;
        this.selectedRating = 5;

        this.initStarWidget();
        this.initCharCounter();
        this.checkUserStatus();
        this.loadReviews();
        this.bindEvents();
    },

    /**
     * bindEvents()
     * WHAT IT DOES: Binds click handlers for review submission.
     */
    bindEvents: function() {
        const btnSubmit = document.getElementById('btnSubmitReview');
        if (btnSubmit) {
            btnSubmit.addEventListener('click', function(e) {
                e.preventDefault();
                ReviewsModule.submitReview();
            });
        }
    },

    /**
     * initStarWidget()
     * WHAT IT DOES:
     * Sets up mouseover, mouseout, and click listeners on the 5-star widget.
     * Clicking a star locks in the rating (1 to 5).
     */
    initStarWidget: function() {
        const starsContainer = document.getElementById('starWidgetContainer');
        if (!starsContainer) return;

        const stars = starsContainer.querySelectorAll('.star-item');
        const scoreText = document.getElementById('starRatingScoreText');
        const hiddenInput = document.getElementById('selectedRatingInput');

        // Initial highlight (5 stars default)
        this.highlightStars(this.selectedRating);

        stars.forEach(function(star) {
            // Hover preview
            star.addEventListener('mouseover', function() {
                const rating = parseInt(this.getAttribute('data-star'));
                ReviewsModule.highlightStars(rating);
                if (scoreText) {
                    scoreText.textContent = ReviewsModule.ratingDescriptions[rating] || (rating + " / 5");
                }
            });

            // Restore on mouseout
            star.addEventListener('mouseout', function() {
                ReviewsModule.highlightStars(ReviewsModule.selectedRating);
                if (scoreText) {
                    scoreText.textContent = ReviewsModule.ratingDescriptions[ReviewsModule.selectedRating] || 
                                           (ReviewsModule.selectedRating + " / 5");
                }
            });

            // Lock rating on click
            star.addEventListener('click', function() {
                ReviewsModule.selectedRating = parseInt(this.getAttribute('data-star'));
                if (hiddenInput) {
                    hiddenInput.value = ReviewsModule.selectedRating;
                }
                ReviewsModule.highlightStars(ReviewsModule.selectedRating);
                if (scoreText) {
                    scoreText.textContent = ReviewsModule.ratingDescriptions[ReviewsModule.selectedRating];
                }
            });
        });
    },

    /**
     * highlightStars()
     * Helper that adds the 'active' class to stars up to the given count.
     */
    highlightStars: function(count) {
        const starsContainer = document.getElementById('starWidgetContainer');
        if (!starsContainer) return;
        const stars = starsContainer.querySelectorAll('.star-item');
        stars.forEach(function(s) {
            const starVal = parseInt(s.getAttribute('data-star'));
            if (starVal <= count) {
                s.classList.add('active');
            } else {
                s.classList.remove('active');
            }
        });
    },

    /**
     * initCharCounter()
     * WHAT IT DOES: Live counter for the 300-character review textarea.
     */
    initCharCounter: function() {
        const textarea = document.getElementById('reviewCommentInput');
        const counter = document.getElementById('reviewCharCounter');
        if (!textarea || !counter) return;

        textarea.addEventListener('input', function() {
            const length = textarea.value.length;
            counter.textContent = `${length} / 300 characters`;
            if (length >= 280) {
                counter.classList.add('warning');
            } else {
                counter.classList.remove('warning');
            }
        });
    },

    /**
     * checkUserStatus()
     * WHAT IT DOES:
     * 1. Checks if customer is logged in.
     * 2. If logged in, queries eligibility to see if they already reviewed
     *    and if they have a confirmed booking (Verified Attendee).
     */
    checkUserStatus: function() {
        const user = Common.getUser();
        const authNotice = document.getElementById('reviewAuthNotice');
        const reviewForm = document.getElementById('reviewForm');
        const alreadyNotice = document.getElementById('reviewAlreadyReviewedNotice');
        const reviewerNameEl = document.getElementById('reviewerNameDisplay');
        const verifiedBadge = document.getElementById('userVerifiedAttendeeBadge');

        if (!user) {
            // Not logged in: show sign-in prompt, hide review form
            if (authNotice) authNotice.style.display = 'block';
            if (reviewForm) reviewForm.style.display = 'none';
            if (alreadyNotice) alreadyNotice.style.display = 'none';
            return;
        }

        // Logged in: show user info
        if (authNotice) authNotice.style.display = 'none';
        if (reviewerNameEl) reviewerNameEl.textContent = user.name;

        // Check backend eligibility
        Common.apiCall(`/api/reviews/eligibility?customerId=${user.id}&movieId=${this.currentMovieId}`)
            .then(function(res) {
                if (res.alreadyReviewed) {
                    if (reviewForm) reviewForm.style.display = 'none';
                    if (alreadyNotice) alreadyNotice.style.display = 'block';
                } else {
                    if (reviewForm) reviewForm.style.display = 'block';
                    if (alreadyNotice) alreadyNotice.style.display = 'none';
                }

                // Show Verified Attendee badge if user has booked this movie
                if (verifiedBadge) {
                    verifiedBadge.style.display = res.hasBooked ? 'inline-flex' : 'none';
                }
            })
            .catch(function(err) {
                console.warn("Could not check review eligibility:", err);
                if (reviewForm) reviewForm.style.display = 'block';
            });
    },

    /**
     * loadReviews()
     * WHAT IT DOES:
     * Calls GET /api/movies/{id}/reviews and renders community feedback cards.
     */
    loadReviews: function() {
        const container = document.getElementById('reviewsList');
        const countSpan = document.getElementById('reviewsCountBadge');
        const avgScoreSpan = document.getElementById('reviewsAvgScoreDisplay');
        if (!container || !this.currentMovieId) return;

        container.innerHTML = Common.renderSpinner ? Common.renderSpinner('Loading audience reviews...') : '<p style="color: #6b7280; text-align: center; padding: 2rem;">Loading audience reviews...</p>';

        Common.apiCall('/api/movies/' + this.currentMovieId + '/reviews')
            .then(function(reviews) {
                if (!reviews || reviews.length === 0) {
                    container.innerHTML = Common.renderEmptyState ?
                        Common.renderEmptyState('✍️', 'No Reviews Yet', 'Be the first audience member to share your thoughts and rate this blockbuster!') :
                        `
                        <div class="empty-state">
                            <div class="empty-state-icon">✍️</div>
                            <strong class="empty-state-title">No reviews yet</strong>
                            <p class="empty-state-desc">Be the first audience member to share your thoughts!</p>
                        </div>
                    `;
                    if (countSpan) countSpan.textContent = '0 reviews';
                    return;
                }

                // Compute summary stats
                let sum = 0;
                reviews.forEach(function(r) { sum += (r.stars || r.rating || 5); });
                const avg = (sum / reviews.length).toFixed(1);

                if (countSpan) countSpan.textContent = `${reviews.length} review${reviews.length > 1 ? 's' : ''}`;
                if (avgScoreSpan) avgScoreSpan.textContent = `⭐ ${avg} / 5.0`;

                // Render review items
                let html = '';
                reviews.forEach(function(r) {
                    const starsCount = r.stars || r.rating || 5;
                    const starsDisplay = '★'.repeat(starsCount) + '☆'.repeat(5 - starsCount);
                    const author = r.customerName || (r.customer ? r.customer.name : 'Moviegoer');
                    const text = r.comment || r.reviewText || '';
                    const isVerified = r.verifiedBooking === true;

                    html += `
                        <div class="review-card-item">
                            <div style="display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 0.5rem; flex-wrap: wrap; gap: 0.5rem;">
                                <div style="display: flex; align-items: center; gap: 0.65rem;">
                                    <div style="width: 38px; height: 38px; border-radius: 50%; background: #fee2e2; color: var(--primary-red); display: flex; align-items: center; justify-content: center; font-weight: 800; font-size: 1rem;">
                                        ${author.charAt(0).toUpperCase()}
                                    </div>
                                    <div>
                                        <strong style="color: #111827; font-size: 0.98rem; display: block;">${author}</strong>
                                        <span style="font-size: 0.78rem; color: #9ca3af;">Posted on ${r.reviewDate || 'Recently'}</span>
                                    </div>
                                </div>
                                <div style="display: flex; align-items: center; gap: 0.5rem;">
                                    ${isVerified ? '<span class="verified-attendee-badge">✓ Verified Attendee</span>' : ''}
                                    <span style="color: #f59e0b; font-size: 1.15rem; letter-spacing: 2px;">${starsDisplay}</span>
                                    <strong style="font-size: 0.95rem; color: #374151;">${starsCount}.0</strong>
                                </div>
                            </div>
                            <p style="color: #374151; font-size: 0.92rem; line-height: 1.6; margin: 0.5rem 0 0 0; word-break: break-word;">
                                ${text}
                            </p>
                        </div>
                    `;
                });

                container.innerHTML = html;
            })
            .catch(function(err) {
                console.error("Error loading reviews:", err);
                container.innerHTML = '<p style="color: red; text-align: center; padding: 2rem;">Could not load reviews from server.</p>';
            });
    },

    /**
     * submitReview()
     * WHAT IT DOES:
     * 1. Validates authentication (prompts login if not signed in).
     * 2. Validates stars (1-5) and comment (max 300 chars).
     * 3. Sends POST /api/reviews.
     * 4. On success: updates movie average rating badge, shows toast, and refreshes reviews.
     */
    submitReview: function() {
        const user = Common.getUser();
        if (!user) {
            Common.showToast('Please sign in to submit a review', 'error');
            setTimeout(function() {
                window.location.href = 'login.html?redirect=' + encodeURIComponent(window.location.pathname + window.location.search);
            }, 600);
            return;
        }

        const rating = this.selectedRating || 5;
        const textarea = document.getElementById('reviewCommentInput');
        const comment = textarea ? textarea.value.trim() : '';

        // Constraint check: comment required and max 300 chars (FR12)
        if (!comment) {
            Common.showToast('Please enter your review comments (up to 300 characters).', 'error');
            if (textarea) textarea.focus();
            return;
        }

        if (comment.length > 300) {
            Common.showToast(`Comment too long (${comment.length} / 300 characters). Please shorten your review.`, 'error');
            return;
        }

        const btnSubmit = document.getElementById('btnSubmitReview');
        if (btnSubmit) {
            btnSubmit.disabled = true;
            btnSubmit.textContent = 'Submitting...';
        }

        const payload = {
            movieId: this.currentMovieId,
            customerId: user.id,
            stars: rating,
            comment: comment
        };

        Common.apiCall('/api/reviews', 'POST', payload)
            .then(function(res) {
                Common.showToast('Thank you! Your review has been published.', 'success');
                if (textarea) textarea.value = '';

                // Update detail header badge with newly recalculated rating
                if (res.newMovieRating) {
                    const badge = document.getElementById('detailRatingBadge');
                    if (badge) {
                        badge.innerHTML = `⭐ ${res.newMovieRating} / 5.0`;
                    }
                    const avgScore = document.getElementById('reviewsAvgScoreDisplay');
                    if (avgScore) {
                        avgScore.textContent = `⭐ ${res.newMovieRating} / 5.0`;
                    }
                }

                // Switch form to "Already Reviewed" state
                ReviewsModule.checkUserStatus();

                // Reload reviews list
                ReviewsModule.loadReviews();
            })
            .catch(function(err) {
                Common.showToast(err || 'Failed to submit review', 'error');
                if (btnSubmit) {
                    btnSubmit.disabled = false;
                    btnSubmit.textContent = 'Submit Review (FR12)';
                }
            });
    }
};

window.ReviewsModule = ReviewsModule;
