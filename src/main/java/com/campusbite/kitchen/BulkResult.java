package com.campusbite.kitchen;

/**
 * M7 Kitchen Order Board (owner: Fatemeh).
 * The result of a bulk status change: how many orders changed and how many were skipped.
 */
public class BulkResult {

    private final int changed;
    private final int skipped;

    /** Creates the result. */
    public BulkResult(int changed, int skipped) {
        this.changed = changed;
        this.skipped = skipped;
    }

    /** "3 changed, 1 skipped". */
    public String getMessage() {
        return changed + " changed, " + skipped + " skipped";
    }

    public int getChanged() { return changed; }
    public int getSkipped() { return skipped; }
}
