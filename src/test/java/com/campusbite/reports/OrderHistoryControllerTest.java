package com.campusbite.reports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.campusbite.auth.SessionUser;
import com.campusbite.checkout.Order;
import com.campusbite.checkout.OrderItem;
import com.campusbite.checkout.OrderRepository;
import com.campusbite.checkout.OrderStatus;
import com.campusbite.common.TestAuth;
import com.campusbite.menu.MenuRepository;
import com.campusbite.slots.SlotRepository;
import com.campusbite.users.Role;

/**
 * M8 Order History & Reports (owner: Fatemeh).
 * My orders, order detail (owner / other student / staff), cancel, and the sales report
 * page through MockMvc. @Transactional rolls everything back.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class OrderHistoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private SlotRepository slotRepository;

    @Autowired
    private MenuRepository menuRepository;

    /** A student who is NOT the owner of the test orders. */
    private final SessionUser otherStudent = new SessionUser(99L, "Other", "other@uni.edu", Role.STUDENT);

    /** Saves an order of the demo student (user 1): 2 x Chicken biryani. */
    private Long newOrder(OrderStatus status) {
        Order order = new Order();
        order.setUserId(1L);
        order.setSlotId(slotRepository.findByDate(LocalDate.now().plusDays(1)).get(0).getId());
        order.setStatus(status);
        order.setPickupCode("HIS234");
        order.setCreatedAt(LocalDateTime.now());
        order.getItems().add(new OrderItem(1L, "Chicken biryani", 2, 5000));
        order.setTotalIqd(10000);
        return orderRepository.save(order).getId();
    }

    @Test
    void myOrdersIsForStudents() throws Exception {
        mockMvc.perform(get("/orders").with(TestAuth.student())).andExpect(status().isOk());
        mockMvc.perform(get("/orders").with(TestAuth.kitchen())).andExpect(status().isForbidden());
    }

    @Test
    void ownerAndStaffSeeTheOrderButAnotherStudentGets404() throws Exception {
        Long id = newOrder(OrderStatus.PLACED);

        mockMvc.perform(get("/orders/" + id).with(TestAuth.student()))
                .andExpect(status().isOk())
                .andExpect(model().attribute("isOwner", true));
        mockMvc.perform(get("/orders/" + id).with(TestAuth.kitchen())).andExpect(status().isOk());
        mockMvc.perform(get("/orders/" + id).with(TestAuth.as(otherStudent))).andExpect(status().isNotFound());
    }

    @Test
    void cancelPlacedOrderGivesTheStockBack() throws Exception {
        Long id = newOrder(OrderStatus.PLACED);
        int before = menuRepository.findById(1L).get().getStockLeft();

        mockMvc.perform(post("/orders/" + id + "/cancel").with(TestAuth.student()))
                .andExpect(redirectedUrl("/orders/" + id + "?cancelled"));

        assertThat(orderRepository.findById(id).get().getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(menuRepository.findById(1L).get().getStockLeft()).isEqualTo(before + 2);
    }

    @Test
    void preparingOrderCannotBeCancelled() throws Exception {
        Long id = newOrder(OrderStatus.PREPARING);

        mockMvc.perform(post("/orders/" + id + "/cancel").with(TestAuth.student()))
                .andExpect(redirectedUrl("/orders/" + id))
                .andExpect(flash().attributeExists("errorMessage"));
        assertThat(orderRepository.findById(id).get().getStatus()).isEqualTo(OrderStatus.PREPARING);
    }

    @Test
    void salesReportIsForAdminsAndChecksTheRange() throws Exception {
        mockMvc.perform(get("/admin/reports").with(TestAuth.admin())).andExpect(status().isOk());
        mockMvc.perform(get("/admin/reports").with(TestAuth.admin())
                        .param("from", "2026-12-01").param("to", "2026-11-01"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("errorMessage"));
        mockMvc.perform(get("/admin/reports").with(TestAuth.kitchen())).andExpect(status().isForbidden());
    }
}
