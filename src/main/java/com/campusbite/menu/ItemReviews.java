package com.campusbite.menu;

import java.util.List;

/**
 * M3 Menu Catalogue (owner: Pasha).
 * Everything the item page needs about reviews, built by ReviewService in one call:
 * the reviews, the average, and whether the current user may write / already wrote one.
 */
public class ItemReviews {

    private final List<Review> reviews;
    private final RatingSummary summary;
    private final boolean canReview;
    private final boolean hasMyReview;

    /** Creates the bundle. */
    public ItemReviews(List<Review> reviews, RatingSummary summary, boolean canReview, boolean hasMyReview) {
        this.reviews = reviews;
        this.summary = summary;
        this.canReview = canReview;
        this.hasMyReview = hasMyReview;
    }

    public List<Review> getReviews() { return reviews; }
    public RatingSummary getSummary() { return summary; }
    public boolean isCanReview() { return canReview; }
    public boolean isHasMyReview() { return hasMyReview; }
}
