package com.campusbite.checkout;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

/**
 * M5/M6 (owner: Hananeh).
 * My pages with Spring Security: every POST needs the CSRF token, and the checkout page
 * shows who is ordering (sec:authentication="name").
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CheckoutSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void postsWithoutCsrfTokenAreRefused() throws Exception {
        mockMvc.perform(post("/cart/add").with(user("student@campusbite.test").roles("STUDENT"))
                        .param("itemId", "1"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/checkout").with(user("student@campusbite.test").roles("STUDENT"))
                        .param("slotId", "13"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/admin/slots").with(user("admin@campusbite.test").roles("ADMIN"))
                        .param("date", "2030-01-01").param("from", "11:00").param("to", "12:00")
                        .param("capacity", "20"))
                .andExpect(status().isForbidden());
    }

    @Test
    void checkoutPageShowsWhoIsOrdering() throws Exception {
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/cart/add").session(session).with(TestAuth.student()).param("itemId", "10"));

        mockMvc.perform(get("/checkout").session(session).with(TestAuth.student()))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Ordering as")))
                .andExpect(content().string(Matchers.containsString("student@campusbite.test")));
    }
}
