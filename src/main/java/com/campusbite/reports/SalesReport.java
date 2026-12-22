package com.campusbite.reports;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * M8 Order History & Reports (owner: Fatemeh).
 * Everything the sales report page shows for one date range (built by ReportService).
 */
public class SalesReport {

    private final LocalDate from;
    private final LocalDate to;
    private final List<DailySales> days;
    private final List<TopItem> topItems;
    private final Map<String, Integer> ordersByStatus;

    /** Creates the report. */
    public SalesReport(LocalDate from, LocalDate to, List<DailySales> days, List<TopItem> topItems,
                       Map<String, Integer> ordersByStatus) {
        this.from = from;
        this.to = to;
        this.days = days;
        this.topItems = topItems;
        this.ordersByStatus = ordersByStatus;
    }

    /** Collected orders in the range (sum of the daily rows). */
    public int getTotalOrders() {
        int total = 0;
        for (DailySales day : days) {
            total += day.getOrders();
        }
        return total;
    }

    /** Money from collected orders in the range. */
    public int getTotalRevenueIqd() {
        int total = 0;
        for (DailySales day : days) {
            total += day.getRevenueIqd();
        }
        return total;
    }

    /** "125,000 IQD". */
    public String getTotalRevenueLabel() {
        return String.format(Locale.US, "%,d IQD", getTotalRevenueIqd());
    }

    /** How many orders of one status were created in the range (0 if none). */
    public int countOf(String status) {
        Integer count = ordersByStatus.get(status);
        return count == null ? 0 : count;
    }

    /** Share of READY orders that were never picked up: NO_SHOW / (COLLECTED + NO_SHOW). */
    public String getNoShowRateLabel() {
        int noShow = countOf("NO_SHOW");
        int finished = countOf("COLLECTED") + noShow;
        if (finished == 0) {
            return "-";
        }
        return String.format(Locale.US, "%.1f%%", 100.0 * noShow / finished);
    }

    /** The x-axis labels of the chart, e.g. ["14 Nov", "15 Nov"]. */
    public List<String> getChartLabels() {
        DateTimeFormatter format = DateTimeFormatter.ofPattern("d MMM");
        List<String> labels = new ArrayList<>();
        for (DailySales day : days) {
            labels.add(day.getDate().format(format));
        }
        return labels;
    }

    /** The bar heights of the chart: revenue per day in IQD. */
    public List<Integer> getChartValues() {
        List<Integer> values = new ArrayList<>();
        for (DailySales day : days) {
            values.add(day.getRevenueIqd());
        }
        return values;
    }

    public LocalDate getFrom() { return from; }
    public LocalDate getTo() { return to; }
    public List<DailySales> getDays() { return days; }
    public List<TopItem> getTopItems() { return topItems; }
    public Map<String, Integer> getOrdersByStatus() { return ordersByStatus; }
}
