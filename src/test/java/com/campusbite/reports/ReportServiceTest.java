package com.campusbite.reports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import com.campusbite.checkout.JdbcOrderRepository;
import com.campusbite.checkout.Order;
import com.campusbite.checkout.OrderItem;
import com.campusbite.checkout.OrderStatus;
import com.campusbite.common.BusinessException;
import com.campusbite.common.ClockConfig;
import com.campusbite.slots.JdbcSlotRepository;

/**
 * M8 Order History & Reports (owner: Fatemeh).
 * The report SQL on H2. @BeforeEach saves some orders with chosen dates and statuses
 * (with Hananeh's JdbcOrderRepository); every test is rolled back.
 */
@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import({ReportRepository.class, ReportService.class, ClockConfig.class,
        JdbcOrderRepository.class, JdbcSlotRepository.class})
class ReportServiceTest {

    @Autowired
    private ReportService reportService;

    @Autowired
    private JdbcOrderRepository orders;

    @Autowired
    private JdbcSlotRepository slots;

    private final LocalDate today = LocalDate.now();

    private void order(OrderStatus status, LocalDateTime createdAt, long itemId, int qty, int price) {
        Order order = new Order();
        order.setUserId(1L);
        order.setSlotId(slots.findByDate(today).get(0).getId());
        order.setStatus(status);
        order.setPickupCode("REP234");
        order.setCreatedAt(createdAt);
        order.getItems().add(new OrderItem(itemId, "item", qty, price));
        order.setTotalIqd(qty * price);
        orders.save(order);
    }

    @BeforeEach
    void someOrders() {
        LocalDateTime yesterday = today.minusDays(1).atTime(12, 0);
        order(OrderStatus.COLLECTED, yesterday, 1L, 2, 5000);                       // 10,000 biryani
        order(OrderStatus.COLLECTED, yesterday.plusHours(11).plusMinutes(59), 10L, 4, 750);  // 23:59, 3,000 ayran
        order(OrderStatus.COLLECTED, today.atTime(11, 0), 1L, 1, 5000);             // 5,000 biryani
        order(OrderStatus.CANCELLED, today.atTime(11, 30), 14L, 1, 2000);           // not revenue
        order(OrderStatus.NO_SHOW, today.atTime(11, 45), 14L, 1, 2000);             // not revenue
        order(OrderStatus.COLLECTED, today.minusDays(20).atTime(12, 0), 6L, 1, 2500); // outside 7 days
    }

    @Test
    void defaultReportIsTheLastSevenDays() {
        SalesReport report = reportService.defaultReport();

        assertThat(report.getFrom()).isEqualTo(today.minusDays(6));
        assertThat(report.getDays()).hasSize(2);
        assertThat(report.getDays().get(0).getOrders()).isEqualTo(2);      // 23:59 still counts for yesterday
        assertThat(report.getDays().get(0).getRevenueIqd()).isEqualTo(13000);
        assertThat(report.getTotalRevenueIqd()).isEqualTo(18000);
        assertThat(report.getTotalRevenueLabel()).isEqualTo("18,000 IQD");
    }

    @Test
    void topItemsAndStatusCounts() {
        SalesReport report = reportService.buildReport(today.minusDays(6), today);

        assertThat(report.getTopItems().get(0).getName()).isEqualTo("Ayran");        // 4 pieces
        assertThat(report.getTopItems().get(1).getName()).isEqualTo("Chicken biryani");
        assertThat(report.getTopItems().get(1).getQuantity()).isEqualTo(3);
        assertThat(report.countOf("CANCELLED")).isEqualTo(1);
        assertThat(report.getNoShowRateLabel()).isEqualTo("25.0%");                  // 1 of 4 finished
    }

    @Test
    void endDateIsInclusive() {
        SalesReport onlyYesterday = reportService.buildReport(today.minusDays(1), today.minusDays(1));

        assertThat(onlyYesterday.getTotalOrders()).isEqualTo(2);
    }

    @Test
    void wrongRangesAreRefused() {
        assertThatThrownBy(() -> reportService.buildReport(today, today.minusDays(1)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("start date");
        assertThatThrownBy(() -> reportService.buildReport(today.minusDays(100), today))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("92 days");
    }
}
