package com.campusbite.menu;

import java.util.Locale;

/**
 * M3 Menu Catalogue (owner: Pasha).
 * The average rating of an item and how many reviews it has.
 */
public class RatingSummary {

    private final int count;
    private final double average;

    /** Creates the summary (average is 0 when there are no reviews). */
    public RatingSummary(int count, double average) {
        this.count = count;
        this.average = average;
    }

    /** "4.3 / 5 (7 reviews)" or "No reviews yet". */
    public String getLabel() {
        if (count == 0) {
            return "No reviews yet";
        }
        return String.format(Locale.US, "%.1f / 5 (%d %s)", average, count, count == 1 ? "review" : "reviews");
    }

    public int getCount() { return count; }
    public double getAverage() { return average; }
}
