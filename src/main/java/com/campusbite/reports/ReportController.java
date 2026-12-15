package com.campusbite.reports;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.campusbite.common.BusinessException;

/**
 * M8 Order History & Reports (owner: Fatemeh).
 * The admin sales report page. (Only admins will be let in from Week 10.)
 */
@Controller
public class ReportController {

    private final ReportService reportService;

    /** Constructor injection of the ReportService. */
    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    /**
     * GET /admin/reports?from=2026-11-01&amp;to=2026-11-16 (both optional).
     * A wrong range shows a message and the default report (last 7 days) instead.
     */
    @GetMapping("/admin/reports")
    public String sales(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                        Model model) {
        SalesReport report;
        try {
            report = reportService.buildReport(from, to);
        } catch (BusinessException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            report = reportService.defaultReport();
        }
        model.addAttribute("report", report);
        return "reports/sales";
    }
}
