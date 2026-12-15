package com.campusbite.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.campusbite.common.TestAuth;

/**
 * M1/M2 (owner: Lawk).
 * "Each role opens only its own pages": real requests through MockMvc, with the
 * interceptors active, for a visitor, a student, a kitchen worker and an admin.
 * @Transactional rolls back anything a request changed.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AccessControlTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void visitorsSeePublicPagesOnly() throws Exception {
        mockMvc.perform(get("/menu").with(TestAuth.anonymous())).andExpect(status().isOk());
        mockMvc.perform(get("/menu/items/1").with(TestAuth.anonymous())).andExpect(status().isOk());
        mockMvc.perform(get("/login").with(TestAuth.anonymous())).andExpect(status().isOk());
        mockMvc.perform(get("/register").with(TestAuth.anonymous())).andExpect(status().isOk());
        mockMvc.perform(get("/orders").with(TestAuth.anonymous()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?next=%2Forders"));
        mockMvc.perform(get("/admin/users").with(TestAuth.anonymous()))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void studentCannotOpenKitchenOrAdminPages() throws Exception {
        mockMvc.perform(get("/orders").with(TestAuth.student())).andExpect(status().isOk());
        mockMvc.perform(get("/cart").with(TestAuth.student())).andExpect(status().isOk());
        mockMvc.perform(get("/profile").with(TestAuth.student())).andExpect(status().isOk());
        mockMvc.perform(get("/kitchen").with(TestAuth.student())).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/users").with(TestAuth.student())).andExpect(status().isForbidden());
    }

    @Test
    void kitchenOpensKitchenPagesButNotAdminOrStudentPages() throws Exception {
        mockMvc.perform(get("/kitchen").with(TestAuth.kitchen())).andExpect(status().isOk());
        mockMvc.perform(get("/kitchen/stock").with(TestAuth.kitchen())).andExpect(status().isOk());
        mockMvc.perform(get("/admin/users").with(TestAuth.kitchen())).andExpect(status().isForbidden());
        mockMvc.perform(get("/cart").with(TestAuth.kitchen())).andExpect(status().isForbidden());
    }

    @Test
    void adminOpensAdminAndKitchenPages() throws Exception {
        mockMvc.perform(get("/admin/users").with(TestAuth.admin())).andExpect(status().isOk());
        mockMvc.perform(get("/admin/users/1").with(TestAuth.admin())).andExpect(status().isOk());
        mockMvc.perform(get("/kitchen").with(TestAuth.admin())).andExpect(status().isOk());
        mockMvc.perform(get("/orders").with(TestAuth.admin())).andExpect(status().isForbidden());
    }

    @Test
    void loginGoesBackToTheRequestedPage() throws Exception {
        mockMvc.perform(post("/login").with(TestAuth.anonymous())
                        .param("email", "student@campusbite.test").param("password", "Pass123!")
                        .param("next", "/orders"))
                .andExpect(redirectedUrl("/orders"));
    }

    @Test
    void loginNeverRedirectsToAnotherWebsite() throws Exception {
        mockMvc.perform(post("/login").with(TestAuth.anonymous())
                        .param("email", "student@campusbite.test").param("password", "Pass123!")
                        .param("next", "//evil.example.com"))
                .andExpect(redirectedUrl("/"));
        assertThat(AuthController.isSafeNext("/orders?x=1")).isTrue();
        assertThat(AuthController.isSafeNext("https://evil.example.com")).isFalse();
    }

    @Test
    void wrongPasswordStaysOnTheLoginPage() throws Exception {
        mockMvc.perform(post("/login").with(TestAuth.anonymous())
                        .param("email", "student@campusbite.test").param("password", "wrong"))
                .andExpect(status().isOk());
    }

    @Test
    void registerWithErrorsShowsTheFormAgain() throws Exception {
        mockMvc.perform(post("/register").with(TestAuth.anonymous())
                        .param("fullName", "").param("email", "bad").param("password", "x")
                        .param("confirmPassword", "x"))
                .andExpect(status().isOk());
    }

    @Test
    void adminCanCreateStaffButStudentCannot() throws Exception {
        mockMvc.perform(post("/admin/users/new").with(TestAuth.admin())
                        .param("fullName", "Cook").param("email", "cook@campusbite.test")
                        .param("role", "KITCHEN").param("temporaryPassword", "Temp1234"))
                .andExpect(redirectedUrl("/admin/users?created"));
        mockMvc.perform(post("/admin/users/new").with(TestAuth.student())
                        .param("fullName", "Cook").param("email", "cook2@campusbite.test")
                        .param("role", "KITCHEN").param("temporaryPassword", "Temp1234"))
                .andExpect(status().isForbidden());
    }
}
