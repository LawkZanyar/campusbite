package com.campusbite.reports;

import java.time.LocalDate;
import java.util.Locale;

/**
 * M8 Order History & Reports (owner: Fatemeh).
 * One row of the sales report: a day, how many orders were collected and the money.
 */
public class DailySales {

    private final LocalDate date;
    private final int orders;
    private final int revenueIqd;

    /** Creates one row. */
    public DailySales(LocalDate date, int orders, int revenueIqd) {
        this.date = date;
        this.orders = orders;
        this.revenueIqd = revenueIqd;
    }

    /** "12,500 IQD". */
    public String getRevenueLabel() {
        return String.format(Locale.US, "%,d IQD", revenueIqd);
    }

    public LocalDate getDate() { return date; }
    public int getOrders() { return orders; }
    public int getRevenueIqd() { return revenueIqd; }
}
