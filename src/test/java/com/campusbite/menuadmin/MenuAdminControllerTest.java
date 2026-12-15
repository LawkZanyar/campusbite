package com.campusbite.menuadmin;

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

import com.campusbite.checkout.Order;
import com.campusbite.checkout.OrderItem;
import com.campusbite.checkout.OrderRepository;
import com.campusbite.checkout.OrderStatus;
import com.campusbite.common.TestAuth;
import com.campusbite.slots.SlotRepository;

/**
 * M4 Menu & Stock Management (owner: Pasha).
 * My admin and kitchen pages through MockMvc: who may open them, validation errors,
 * and the main actions. Uses Lawk's TestAuth to log in. @Transactional rolls back.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MenuAdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private SlotRepository slotRepository;

    @Test
    void onlyAdminsManageItemsAndCategories() throws Exception {
        mockMvc.perform(get("/admin/items").with(TestAuth.admin())).andExpect(status().isOk());
        mockMvc.perform(get("/admin/categories").with(TestAuth.admin())).andExpect(status().isOk());
        mockMvc.perform(get("/admin/items").with(TestAuth.kitchen())).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/items").with(TestAuth.student())).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/items").with(TestAuth.anonymous())).andExpect(status().is3xxRedirection());
    }

    @Test
    void kitchenAndAdminManageStockButStudentsCannot() throws Exception {
        mockMvc.perform(get("/kitchen/stock").with(TestAuth.kitchen())).andExpect(status().isOk());
        mockMvc.perform(post("/kitchen/stock").with(TestAuth.kitchen()).param("left_1", "5"))
                .andExpect(redirectedUrl("/kitchen/stock?saved"));
        mockMvc.perform(post("/kitchen/stock").with(TestAuth.kitchen()).param("left_1", "abc"))
                .andExpect(flash().attributeExists("errorMessage"));
        mockMvc.perform(get("/kitchen/stock").with(TestAuth.student())).andExpect(status().isForbidden());
    }

    @Test
    void createItemWithValidAndInvalidInput() throws Exception {
        mockMvc.perform(post("/admin/items/new").with(TestAuth.admin())
                        .param("name", "Samoon").param("priceIqd", "500").param("categoryId", "2")
                        .param("available", "true"))
                .andExpect(redirectedUrl("/admin/items?created"));
        mockMvc.perform(post("/admin/items/new").with(TestAuth.admin())
                        .param("name", "").param("priceIqd", "abc").param("categoryId", "2"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "name", "priceIqd"));
    }

    @Test
    void orderedItemCannotBeDeleted() throws Exception {
        Order order = new Order();
        order.setUserId(1L);
        order.setSlotId(slotRepository.findByDate(LocalDate.now()).get(0).getId());
        order.setStatus(OrderStatus.PLACED);
        order.setPickupCode("DEL234");
        order.setCreatedAt(LocalDateTime.now());
        order.getItems().add(new OrderItem(13L, "Bottled water", 1, 500));
        order.setTotalIqd(500);
        orderRepository.save(order);

        mockMvc.perform(post("/admin/items/13/delete").with(TestAuth.admin()))
                .andExpect(redirectedUrl("/admin/items"))
                .andExpect(flash().attributeExists("errorMessage"));
    }

    @Test
    void categoryRules() throws Exception {
        mockMvc.perform(post("/admin/categories").with(TestAuth.admin()).param("name", "Salads").param("sortOrder", "5"))
                .andExpect(redirectedUrl("/admin/categories?saved"));
        mockMvc.perform(post("/admin/categories").with(TestAuth.admin()).param("name", "").param("sortOrder", "5"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "name"));
        mockMvc.perform(post("/admin/categories/1/delete").with(TestAuth.admin()))
                .andExpect(flash().attribute("errorMessage", "This category still has items. Move or delete its items first."));
    }
}
