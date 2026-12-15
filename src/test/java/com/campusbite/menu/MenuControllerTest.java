package com.campusbite.menu;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import javax.servlet.http.Cookie;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * M3 Menu Catalogue (owner: Pasha).
 * Sends real HTTP requests to the menu pages through MockMvc (no browser, no server):
 * the whole app runs on the H2 test database.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MenuControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void choosingAFilterSavesItInTheCookie() throws Exception {
        mockMvc.perform(get("/menu").param("category", "3").param("veg", "true"))
                .andExpect(status().isOk())
                .andExpect(cookie().value("menuFilter", "3|1"))
                .andExpect(cookie().maxAge("menuFilter", 30 * 24 * 60 * 60))
                .andExpect(model().attribute("selectedCategory", 3L));
    }

    @Test
    void withoutParametersTheCookieFilterIsUsed() throws Exception {
        mockMvc.perform(get("/menu").cookie(new Cookie("menuFilter", "4|0")))
                .andExpect(status().isOk())
                .andExpect(model().attribute("selectedCategory", 4L))
                .andExpect(content().string(Matchers.containsString("Baklava")))
                .andExpect(content().string(Matchers.not(Matchers.containsString("Chicken biryani"))));
    }

    @Test
    void searchFindsItemsByName() throws Exception {
        mockMvc.perform(get("/menu").param("q", "shawarma"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Chicken shawarma")))
                .andExpect(content().string(Matchers.not(Matchers.containsString("Ayran"))));
    }

    @Test
    void clearFiltersDeletesTheCookie() throws Exception {
        mockMvc.perform(get("/menu/clear-filters"))
                .andExpect(status().is3xxRedirection())
                .andExpect(cookie().maxAge("menuFilter", 0));
    }

    @Test
    void itemPageShowsNoReviewsYetAndUnknownItemIs404() throws Exception {
        mockMvc.perform(get("/menu/items/1"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("No reviews yet")));
        mockMvc.perform(get("/menu/items/999")).andExpect(status().isNotFound());
    }
}
