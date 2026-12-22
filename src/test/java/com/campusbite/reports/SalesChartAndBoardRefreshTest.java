package com.campusbite.reports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.campusbite.checkout.Order;
import com.campusbite.checkout.OrderItem;
import com.campusbite.checkout.OrderRepository;
import com.campusbite.checkout.OrderStatus;
import com.campusbite.common.TestAuth;
import com.campusbite.slots.SlotRepository;

/**
 * M7/M8 (owner: Fatemeh).
 * Week 12 features: the chart data on the sales report and the board fragment used by
 * the auto-refresh (kitchen.js).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SalesChartAndBoardRefreshTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private SlotRepository slotRepository;

    @Test
    void chartLabelsAndValuesComeFromTheDailyRows() {
        SalesReport report = new SalesReport(LocalDate.of(2026, 11, 14), LocalDate.of(2026, 11, 15),
                List.of(new DailySales(LocalDate.of(2026, 11, 14), 2, 7500),
                        new DailySales(LocalDate.of(2026, 11, 15), 1, 5000)),
                List.of(), java.util.Map.of());

        assertThat(report.getChartLabels()).containsExactly("14 Nov", "15 Nov");
        assertThat(report.getChartValues()).containsExactly(7500, 5000);
    }

    @Test
    void reportPageContainsTheChartWithEscapedData() throws Exception {
        Order order = new Order();
        order.setUserId(1L);
        order.setSlotId(slotRepository.findByDate(LocalDate.now()).get(0).getId());
        order.setStatus(OrderStatus.COLLECTED);
        order.setPickupCode("CHT234");
        order.setCreatedAt(LocalDateTime.now());
        order.getItems().add(new OrderItem(1L, "Chicken biryani", 2, 5000));
        order.setTotalIqd(10000);
        orderRepository.save(order);

        mockMvc.perform(get("/admin/reports").with(TestAuth.admin()))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("revenueChart")))
                .andExpect(content().string(Matchers.containsString("const values = [10000]")));
    }

    @Test
    void boardFragmentIsOnlyTheBoardAndOnlyForStaff() throws Exception {
        mockMvc.perform(get("/kitchen/fragment").with(TestAuth.kitchen()))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.not(Matchers.containsString("<html"))));
        mockMvc.perform(get("/kitchen/fragment").with(TestAuth.student())).andExpect(status().isForbidden());
    }
}
