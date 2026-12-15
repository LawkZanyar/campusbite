package com.campusbite.reports;

import java.util.Locale;

/**
 * M8 Order History & Reports (owner: Fatemeh).
 * One of the best-selling items: its name, how many were sold and for how much.
 */
public class TopItem {

    private final String name;
    private final int quantity;
    private final int revenueIqd;

    /** Creates one row. */
    public TopItem(String name, int quantity, int revenueIqd) {
        this.name = name;
        this.quantity = quantity;
        this.revenueIqd = revenueIqd;
    }

    /** "12,500 IQD". */
    public String getRevenueLabel() {
        return String.format(Locale.US, "%,d IQD", revenueIqd);
    }

    public String getName() { return name; }
    public int getQuantity() { return quantity; }
    public int getRevenueIqd() { return revenueIqd; }
}
