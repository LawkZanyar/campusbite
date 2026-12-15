package com.campusbite.menu;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.campusbite.auth.SessionUser;
import com.campusbite.checkout.OrderRepository;
import com.campusbite.common.BusinessException;
import com.campusbite.common.NotFoundException;

/**
 * M3 Menu Catalogue (owner: Pasha).
 * Business rule 8 for reviews: rating 1-5, comment up to 500 characters, only for items
 * the student has COLLECTED, one review per student per item (edit or delete it).
 */
@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final OrderRepository orderRepository;

    /** My ReviewRepository and Hananeh's OrderRepository (contract: hasCollectedItem). */
    public ReviewService(ReviewRepository reviewRepository, OrderRepository orderRepository) {
        this.reviewRepository = reviewRepository;
        this.orderRepository = orderRepository;
    }

    /** True if this user may review the item: a student with a COLLECTED order containing it. */
    public boolean canReview(SessionUser user, Long itemId) {
        if (user == null || !user.isStudent()) {
            return false;
        }
        return orderRepository.hasCollectedItem(user.getId(), itemId);
    }

    /** Everything the item page needs about reviews (user may be null = not logged in). */
    public ItemReviews getItemReviews(Long itemId, SessionUser user) {
        List<Review> reviews = reviewRepository.findByItem(itemId);
        RatingSummary summary = reviewRepository.summaryForItem(itemId);
        boolean hasMine = user != null && reviewRepository.findByItemAndUser(itemId, user.getId()).isPresent();
        return new ItemReviews(reviews, summary, canReview(user, itemId), hasMine);
    }

    /** The user's existing review of this item, if any (to pre-fill the form). */
    public Optional<Review> findMyReview(Long userId, Long itemId) {
        return reviewRepository.findByItemAndUser(itemId, userId);
    }

    /** All reviews written by this user (the "My reviews" page). */
    public List<Review> findMyReviews(Long userId) {
        return reviewRepository.findByUser(userId);
    }

    /**
     * Saves the user's review: INSERT the first time, UPDATE if they already reviewed it.
     *
     * @throws BusinessException if the user never collected this item
     */
    public void saveReview(SessionUser user, Long itemId, ReviewForm form) {
        if (!canReview(user, itemId)) {
            throw new BusinessException("You can only review items you have picked up.");
        }
        String comment = (form.getComment() == null || form.getComment().isBlank()) ? null : form.getComment().trim();
        Optional<Review> existing = reviewRepository.findByItemAndUser(itemId, user.getId());
        if (existing.isPresent()) {
            Review review = existing.get();
            review.setRating(form.getRating());
            review.setComment(comment);
            reviewRepository.update(review);
        } else {
            Review review = new Review();
            review.setMenuItemId(itemId);
            review.setUserId(user.getId());
            review.setRating(form.getRating());
            review.setComment(comment);
            reviewRepository.insert(review);
        }
    }

    /**
     * Deletes one of the user's own reviews.
     *
     * @throws NotFoundException if it does not exist or belongs to somebody else
     */
    public void deleteReview(Long userId, Long reviewId) {
        int deleted = reviewRepository.deleteOwn(reviewId, userId);
        if (deleted == 0) {
            throw new NotFoundException("Review " + reviewId + " was not found.");
        }
    }
}
