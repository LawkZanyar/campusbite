package com.campusbite.reports;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import org.springframework.stereotype.Service;

import com.campusbite.common.BusinessException;

/**
 * M8 Order History & Reports (owner: Fatemeh).
 * Builds the admin sales report for a date range and checks the range.
 */
@Service
public class ReportService {

    /** The longest range we allow (about 3 months), so the report stays fast and readable. */
    public static final int MAX_DAYS = 92;
    /** How many best sellers to show. */
    public static final int TOP_ITEMS = 5;

    private final ReportRepository reportRepository;
    private final Clock clock;

    /** Constructor injection of my repository and the shared Clock. */
    public ReportService(ReportRepository reportRepository, Clock clock) {
        this.reportRepository = reportRepository;
        this.clock = clock;
    }

    /**
     * The report from "from" to "to", both days included. Missing dates = the last 7 days.
     * The SQL uses "to + 1 day" as an EXCLUSIVE end (created_at &lt; that midnight), so every
     * order of the last day counts, even one at 23:59.
     *
     * @throws BusinessException if from is after to, or the range is longer than 92 days
     */
    public SalesReport buildReport(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            return defaultReport();
        }
        if (from.isAfter(to)) {
            throw new BusinessException("The start date must be on or before the end date.");
        }
        long days = ChronoUnit.DAYS.between(from, to) + 1;
        if (days > MAX_DAYS) {
            throw new BusinessException("Please choose at most " + MAX_DAYS + " days.");
        }
        LocalDate toExclusive = to.plusDays(1);
        return new SalesReport(from, to,
                reportRepository.revenuePerDay(from, toExclusive),
                reportRepository.topItems(from, toExclusive, TOP_ITEMS),
                reportRepository.countByStatus(from, toExclusive));
    }

    /** The last 7 days including today. */
    public SalesReport defaultReport() {
        LocalDate today = LocalDate.now(clock);
        return buildReport(today.minusDays(6), today);
    }
}
