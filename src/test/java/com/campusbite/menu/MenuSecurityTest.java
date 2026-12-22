package com.campusbite.menu;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.campusbite.common.TestAuth;

/**
 * M3/M4 (owner: Pasha).
 * My pages with Spring Security: sec:authorize shows the right parts per role, and every
 * POST needs the CSRF token (TestAuth adds it; user(...) alone does not).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MenuSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void visitorsSeeAddToCartAndALoginHint() throws Exception {
        mockMvc.perform(get("/menu/items/1"))
                .andExpect(content().string(Matchers.containsString("action=\"/cart/add\"")))
                .andExpect(content().string(Matchers.containsString("to order or to review")));
    }

    @Test
    void staffDoNotSeeAddToCart() throws Exception {
        mockMvc.perform(get("/menu/items/1").with(TestAuth.kitchen()))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.not(Matchers.containsString("action=\"/cart/add\""))));
    }

    @Test
    void postsWithoutCsrfTokenAreRefused() throws Exception {
        mockMvc.perform(post("/admin/items/new").with(user("admin@campusbite.test").roles("ADMIN"))
                        .param("name", "Samoon").param("priceIqd", "500").param("categoryId", "2"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/kitchen/stock").with(user("kitchen@campusbite.test").roles("KITCHEN"))
                        .param("left_1", "5"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/reviews/1/delete").with(user("student@campusbite.test").roles("STUDENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void theSamePostWithTheTokenWorks() throws Exception {
        mockMvc.perform(post("/admin/items/new").with(TestAuth.admin())
                        .param("name", "Samoon").param("priceIqd", "500").param("categoryId", "2"))
                .andExpect(redirectedUrl("/admin/items?created"));
    }
}
