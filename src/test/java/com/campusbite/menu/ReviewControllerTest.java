package com.campusbite.menu;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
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
 * M3 Menu Catalogue (owner: Pasha).
 * The review pages through MockMvc: only students, only for collected items, validation.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ReviewControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private SlotRepository slotRepository;

    /** The demo student (user 1) picks up a Baklava (item 14). */
    private void studentCollectedBaklava() {
        Order order = new Order();
        order.setUserId(1L);
        order.setSlotId(slotRepository.findByDate(LocalDate.now()).get(0).getId());
        order.setStatus(OrderStatus.COLLECTED);
        order.setPickupCode("REV234");
        order.setCreatedAt(LocalDateTime.now());
        order.getItems().add(new OrderItem(14L, "Baklava (3 pieces)", 1, 2000));
        order.setTotalIqd(2000);
        orderRepository.save(order);
    }

    @Test
    void reviewPagesAreForStudentsOnly() throws Exception {
        mockMvc.perform(get("/reviews/mine").with(TestAuth.student())).andExpect(status().isOk());
        mockMvc.perform(get("/reviews/mine").with(TestAuth.kitchen())).andExpect(status().isForbidden());
        mockMvc.perform(get("/reviews/mine").with(TestAuth.anonymous())).andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/menu/items/14/review").with(TestAuth.admin())).andExpect(status().isForbidden());
    }

    @Test
    void notCollectedYetSendsTheStudentBack() throws Exception {
        mockMvc.perform(get("/menu/items/14/review").with(TestAuth.student()))
                .andExpect(redirectedUrl("/menu/items/14"));
    }

    @Test
    void afterCollectingTheStudentCanReview() throws Exception {
        studentCollectedBaklava();

        mockMvc.perform(get("/menu/items/14/review").with(TestAuth.student())).andExpect(status().isOk());
        mockMvc.perform(post("/menu/items/14/review").with(TestAuth.student()).param("comment", "no rating"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "rating"));
        mockMvc.perform(post("/menu/items/14/review").with(TestAuth.student())
                        .param("rating", "4").param("comment", "Sweet and fresh"))
                .andExpect(redirectedUrl("/menu/items/14?reviewed"));
        mockMvc.perform(get("/menu/items/14"))
                .andExpect(content().string(Matchers.containsString("Sweet and fresh")))
                .andExpect(content().string(Matchers.containsString("4.0 / 5 (1 review)")));
    }

    @Test
    void deletingSomeoneElsesReviewIs404() throws Exception {
        mockMvc.perform(post("/reviews/999/delete").with(TestAuth.student())).andExpect(status().isNotFound());
    }
}
