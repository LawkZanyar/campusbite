package com.campusbite.slots;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.campusbite.common.TestAuth;

/**
 * M6 Pickup Slots (owner: Hananeh).
 * The admin slot pages through MockMvc: only admins, generate, edit, validation errors.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SlotAdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SlotRepository slotRepository;

    @Test
    void onlyAdminsManageSlots() throws Exception {
        mockMvc.perform(get("/admin/slots").with(TestAuth.admin())).andExpect(status().isOk());
        mockMvc.perform(get("/admin/slots").with(TestAuth.kitchen())).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/slots").with(TestAuth.student())).andExpect(status().isForbidden());
    }

    @Test
    void generateSlotsForADay() throws Exception {
        LocalDate day = LocalDate.now().plusDays(3);
        mockMvc.perform(post("/admin/slots").with(TestAuth.admin())
                        .param("date", day.toString()).param("from", "11:00").param("to", "12:00")
                        .param("capacity", "20"))
                .andExpect(redirectedUrl("/admin/slots?date=" + day + "&created=4"));
    }

    @Test
    void invalidGenerateFormShowsErrors() throws Exception {
        mockMvc.perform(post("/admin/slots").with(TestAuth.admin())
                        .param("date", "2020-01-01").param("from", "11:00").param("to", "12:00")
                        .param("capacity", "0"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "date", "capacity"));
    }

    @Test
    void editCapacity() throws Exception {
        Long id = slotRepository.findByDate(LocalDate.now()).get(0).getId();

        mockMvc.perform(post("/admin/slots/" + id + "/edit").with(TestAuth.admin()).param("capacity", "5"))
                .andExpect(redirectedUrl("/admin/slots?date=" + LocalDate.now() + "&updated"));
        mockMvc.perform(post("/admin/slots/" + id + "/edit").with(TestAuth.admin()).param("capacity", "0"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "capacity"));
        mockMvc.perform(get("/admin/slots/99999/edit").with(TestAuth.admin())).andExpect(status().isNotFound());
    }
}
