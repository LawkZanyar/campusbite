package com.campusbite.checkout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.campusbite.common.TestAuth;
import com.campusbite.slots.SlotRepository;

/**
 * M5 Cart & Checkout (owner: Hananeh).
 * Cart and checkout pages through MockMvc. One MockHttpSession is reused between
 * requests, like a browser keeping its session cookie, so the cart survives.
 * Tomorrow's 11:00 slot is used, so the 15-minute rule passes at any time of day.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CartCheckoutControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SlotRepository slotRepository;

    private Long tomorrowSlotId() {
        return slotRepository.findByDate(LocalDate.now().plusDays(1)).get(0).getId();
    }

    @Test
    void cartAndCheckoutAreForStudentsOnly() throws Exception {
        mockMvc.perform(get("/cart").with(TestAuth.student())).andExpect(status().isOk());
        mockMvc.perform(get("/cart").with(TestAuth.kitchen())).andExpect(status().isForbidden());
        mockMvc.perform(get("/checkout").with(TestAuth.admin())).andExpect(status().isForbidden());
        mockMvc.perform(post("/cart/add").with(TestAuth.anonymous()).param("itemId", "1"))
                .andExpect(header().string("Location", Matchers.endsWith("/login")));   // the login page
    }

    @Test
    void addToCartThenPlaceTheOrder() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/cart/add").session(session).with(TestAuth.student())
                        .param("itemId", "1").param("quantity", "2"))
                .andExpect(redirectedUrl("/menu/items/1"))
                .andExpect(flash().attribute("cartMessage", "2 x Chicken biryani added to your cart."));
        assertThat(((Cart) session.getAttribute("cart")).getItemCount()).isEqualTo(2);

        mockMvc.perform(get("/checkout").session(session).with(TestAuth.student())).andExpect(status().isOk());
        mockMvc.perform(post("/checkout").session(session).with(TestAuth.student())
                        .param("slotId", tomorrowSlotId().toString()).param("note", "extra spicy"))
                .andExpect(redirectedUrlPattern("/orders/*?placed"));
        assertThat(((Cart) session.getAttribute("cart")).isEmpty()).isTrue();
    }

    @Test
    void checkoutWithoutSlotShowsTheError() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/cart/add").session(session).with(TestAuth.student()).param("itemId", "10"));

        mockMvc.perform(post("/checkout").session(session).with(TestAuth.student()))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "slotId"));
    }

    @Test
    void cartLimitsAndSoldOutGiveAMessage() throws Exception {
        mockMvc.perform(post("/cart/add").with(TestAuth.student()).param("itemId", "11").param("quantity", "11"))
                .andExpect(flash().attribute("cartError", "You can order at most 10 of one item."));
        mockMvc.perform(post("/cart/add").with(TestAuth.student()).param("itemId", "8"))
                .andExpect(flash().attributeExists("cartError"));
    }

    @Test
    void emptyCartCheckoutGoesBackToTheCart() throws Exception {
        mockMvc.perform(get("/checkout").with(TestAuth.student())).andExpect(redirectedUrl("/cart"));
    }
}
