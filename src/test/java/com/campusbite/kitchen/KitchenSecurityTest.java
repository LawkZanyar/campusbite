package com.campusbite.kitchen;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;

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
 * My pages with Spring Security: every POST needs the CSRF token, and the order page shows
 * staff-only links with sec:authorize.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class KitchenSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private SlotRepository slotRepository;

    private Long newOrder() {
        Order order = new Order();
        order.setUserId(1L);
        order.setSlotId(slotRepository.findByDate(LocalDate.now().plusDays(1)).get(0).getId());
        order.setStatus(OrderStatus.PLACED);
        order.setPickupCode("SEC234");
        order.setCreatedAt(LocalDateTime.now());
        order.getItems().add(new OrderItem(10L, "Ayran", 1, 750));
        order.setTotalIqd(750);
        return orderRepository.save(order).getId();
    }

    @Test
    void postsWithoutCsrfTokenAreRefused() throws Exception {
        Long id = newOrder();
        mockMvc.perform(post("/kitchen/orders/" + id + "/status").with(user("kitchen@campusbite.test").roles("KITCHEN"))
                        .param("status", "PREPARING"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/kitchen/orders/bulk-status").with(user("kitchen@campusbite.test").roles("KITCHEN"))
                        .param("orderIds", id.toString()).param("status", "READY"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/orders/" + id + "/cancel").with(user("student@campusbite.test").roles("STUDENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void staffSeeKitchenLinksOnTheOrderPageButTheStudentDoesNot() throws Exception {
        Long id = newOrder();

        mockMvc.perform(get("/orders/" + id).with(TestAuth.kitchen()))
                .andExpect(content().string(Matchers.containsString("Full status history")));
        mockMvc.perform(get("/orders/" + id).with(TestAuth.student()))
                .andExpect(content().string(Matchers.not(Matchers.containsString("Full status history"))))
                .andExpect(content().string(Matchers.containsString("Cancel order")));
    }
}
