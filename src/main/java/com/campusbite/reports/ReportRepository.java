package com.campusbite.reports;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * M8 Order History & Reports (owner: Fatemeh).
 * The SQL for the sales report (read only). Dates are a half-open range:
 * created_at &gt;= from AND created_at &lt; toExclusive, so the whole last day is included.
 */
@Repository
public class ReportRepository {

    private final JdbcTemplate jdbcTemplate;

    /** Spring Boot creates the JdbcTemplate from the datasource settings. */
    public ReportRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** One row per day: collected orders and their total. CAST(... AS DATE) cuts off the time. */
    public List<DailySales> revenuePerDay(LocalDate from, LocalDate toExclusive) {
        return jdbcTemplate.query(
                "SELECT CAST(created_at AS DATE) AS sale_day, COUNT(*) AS orders, SUM(total_iqd) AS revenue "
                + "FROM orders WHERE status = 'COLLECTED' AND created_at >= ? AND created_at < ? "
                + "GROUP BY CAST(created_at AS DATE) ORDER BY sale_day",
                (rs, rowNum) -> new DailySales(rs.getDate("sale_day").toLocalDate(),
                        rs.getInt("orders"), rs.getInt("revenue")),
                start(from), start(toExclusive));
    }

    /** The best sellers (collected orders only), most pieces first. */
    public List<TopItem> topItems(LocalDate from, LocalDate toExclusive, int limit) {
        return jdbcTemplate.query(
                "SELECT m.name, SUM(oi.quantity) AS qty, SUM(oi.quantity * oi.unit_price_iqd) AS revenue "
                + "FROM order_items oi "
                + "JOIN orders o ON o.id = oi.order_id "
                + "JOIN menu_items m ON m.id = oi.menu_item_id "
                + "WHERE o.status = 'COLLECTED' AND o.created_at >= ? AND o.created_at < ? "
                + "GROUP BY m.id, m.name ORDER BY qty DESC, m.name LIMIT ?",
                (rs, rowNum) -> new TopItem(rs.getString("name"), rs.getInt("qty"), rs.getInt("revenue")),
                start(from), start(toExclusive), limit);
    }

    /** How many orders of each status were created in the range, e.g. {COLLECTED=12, NO_SHOW=1}. */
    public Map<String, Integer> countByStatus(LocalDate from, LocalDate toExclusive) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        jdbcTemplate.query(
                "SELECT status, COUNT(*) AS cnt FROM orders WHERE created_at >= ? AND created_at < ? "
                + "GROUP BY status ORDER BY status",
                rs -> {
                    counts.put(rs.getString("status"), rs.getInt("cnt"));
                },
                start(from), start(toExclusive));
        return counts;
    }

    /** Helper: midnight at the start of a day, as a SQL TIMESTAMP. */
    private Timestamp start(LocalDate day) {
        return Timestamp.valueOf(day.atStartOfDay());
    }
}
