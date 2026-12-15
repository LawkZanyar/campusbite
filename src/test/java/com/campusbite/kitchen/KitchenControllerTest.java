package com.campusbite.kitchen;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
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

import com.campusbite.checkout.Order;
import com.campusbite.checkout.OrderItem;
import com.campusbite.checkout.OrderRepository;
import com.campusbite.checkout.OrderStatus;
import com.campusbite.common.TestAuth;
import com.campusbite.slots.SlotRepository;

/**
 * M7 Kitchen Order Board (owner: Fatemeh).
 * The board pages through MockMvc: only kitchen/admin, single and bulk status changes.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class KitchenControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private SlotRepository slotRepository;

    /** Saves a PLACED order of the demo student for tomorrow's first slot. */
    private Long newOrder() {
        Order order = new Order();
        order.setUserId(1L);
        order.setSlotId(slotRepository.findByDate(LocalDate.now().plusDays(1)).get(0).getId());
        order.setStatus(OrderStatus.PLACED);
        order.setPickupCode("KIT234");
        order.setCreatedAt(LocalDateTime.now());
        order.getItems().add(new OrderItem(6L, "Falafel wrap", 1, 2500));
        order.setTotalIqd(2500);
        return orderRepository.save(order).getId();
    }

    @Test
    void boardIsForKitchenAndAdminOnly() throws Exception {
        mockMvc.perform(get("/kitchen").with(TestAuth.kitchen())).andExpect(status().isOk());
        mockMvc.perform(get("/kitchen").with(TestAuth.admin())).andExpect(status().isOk());
        mockMvc.perform(get("/kitchen").with(TestAuth.student())).andExpect(status().isForbidden());
        mockMvc.perform(post("/kitchen/orders/1/status").with(TestAuth.student()).param("status", "READY"))
                .andExpect(status().isForbidden());
    }

    @Test
    void singleButtonMovesTheOrderAndHistoryShowsIt() throws Exception {
        Long id = newOrder();

        mockMvc.perform(post("/kitchen/orders/" + id + "/status").with(TestAuth.kitchen()).param("status", "PREPARING"))
                .andExpect(redirectedUrl("/kitchen"))
                .andExpect(flash().attribute("message", "Order #" + id + " is now PREPARING."));
        mockMvc.perform(get("/kitchen/orders/" + id).with(TestAuth.kitchen())).andExpect(status().isOk());
    }

    @Test
    void kitchenCannotCancelAndIllegalMovesAreRefused() throws Exception {
        Long id = newOrder();

        mockMvc.perform(post("/kitchen/orders/" + id + "/status").with(TestAuth.kitchen()).param("status", "CANCELLED"))
                .andExpect(flash().attribute("errorMessage", "Only the student can cancel an order."));
        mockMvc.perform(post("/kitchen/orders/" + id + "/status").with(TestAuth.kitchen()).param("status", "COLLECTED"))
                .andExpect(flash().attributeExists("errorMessage"));
    }

    @Test
    void bulkUpdateCountsChangedAndSkipped() throws Exception {
        Long preparing = newOrder();
        Long placed = newOrder();
        mockMvc.perform(post("/kitchen/orders/" + preparing + "/status").with(TestAuth.kitchen()).param("status", "PREPARING"));

        mockMvc.perform(post("/kitchen/orders/bulk-status").with(TestAuth.kitchen())
                        .param("orderIds", preparing.toString(), placed.toString()).param("status", "READY"))
                .andExpect(flash().attribute("message", "Bulk READY: 1 changed, 1 skipped."));
        mockMvc.perform(post("/kitchen/orders/bulk-status").with(TestAuth.kitchen()).param("status", "READY"))
                .andExpect(flash().attribute("errorMessage", "Tick at least one order first."));
    }
}
