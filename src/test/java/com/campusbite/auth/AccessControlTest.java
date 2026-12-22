package com.campusbite.auth;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.logout;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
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
import com.campusbite.users.User;
import com.campusbite.users.UserRepository;

/**
 * M1/M2 (owner: Lawk).
 * "Each role opens only its own pages", now enforced by Spring Security, plus the login
 * itself (formLogin), logout and CSRF. @Transactional rolls back what a request changed.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AccessControlTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Test
    void visitorsSeePublicPagesOnly() throws Exception {
        mockMvc.perform(get("/menu")).andExpect(status().isOk());
        mockMvc.perform(get("/menu/items/1")).andExpect(status().isOk());
        mockMvc.perform(get("/login")).andExpect(status().isOk());
        mockMvc.perform(get("/register")).andExpect(status().isOk());
        mockMvc.perform(get("/orders")).andExpect(redirectedUrlPattern("**/login"));
        mockMvc.perform(get("/admin/users")).andExpect(redirectedUrlPattern("**/login"));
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
    void loginWithTheRightPasswordStoresTheSessionUser() throws Exception {
        mockMvc.perform(formLogin("/login").user("email", "student@campusbite.test").password("Pass123!"))
                .andExpect(authenticated().withRoles("STUDENT"))
                .andExpect(redirectedUrl("/"))
                .andExpect(request().sessionAttribute("user", Matchers.notNullValue()));
    }

    @Test
    void wrongPasswordAndDeactivatedUserCannotLogIn() throws Exception {
        mockMvc.perform(formLogin("/login").user("email", "student@campusbite.test").password("wrong"))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?error"));

        User student = userRepository.findById(1L).get();
        student.setActive(false);
        userRepository.update(student);
        mockMvc.perform(formLogin("/login").user("email", "student@campusbite.test").password("Pass123!"))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void afterLoginTheUserReturnsToTheRequestedPage() throws Exception {
        // the same session for both requests, like one browser
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(get("/orders").session(session)).andExpect(redirectedUrlPattern("**/login"));
        mockMvc.perform(post("/login").session(session).with(TestAuth.anonymous())
                        .param("email", "student@campusbite.test").param("password", "Pass123!"))
                .andExpect(redirectedUrlPattern("**/orders"));
    }

    @Test
    void postWithoutCsrfTokenIsRefused() throws Exception {
        // logged in as admin, but WITHOUT the hidden _csrf field -> 403
        mockMvc.perform(post("/admin/users/new").with(user("admin@campusbite.test").roles("ADMIN"))
                        .param("fullName", "Cook").param("email", "cook@campusbite.test")
                        .param("role", "KITCHEN").param("temporaryPassword", "Temp1234"))
                .andExpect(status().isForbidden());
    }

    @Test
    void logoutEndsTheSession() throws Exception {
        mockMvc.perform(logout("/logout")).andExpect(redirectedUrl("/menu")).andExpect(unauthenticated());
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
