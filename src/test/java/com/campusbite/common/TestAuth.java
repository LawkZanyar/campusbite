package com.campusbite.common;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.campusbite.auth.CurrentUser;
import com.campusbite.auth.SessionUser;
import com.campusbite.users.Role;

/**
 * SHARED TEST HELPER (owner: Lawk) - used by everybody's MockMvc tests.
 * Makes a test request look like it comes from a logged-in demo user (the seed users:
 * 1 = student, 2 = kitchen, 3 = admin):
 *
 *   mockMvc.perform(get("/orders").with(TestAuth.student()))
 *
 * Week 11 version (Spring Security): it does what a real login does -
 *   1. logs the user in for Spring Security with their role (user(...).roles(...)),
 *   2. stores our SessionUser in the session (like LoginSuccessHandler),
 *   3. adds a valid CSRF token, so POST requests are accepted.
 * The method names did not change, so the teammates' tests work as before.
 */
public final class TestAuth {

    private TestAuth() {
    }

    /** Logged in as the demo student (user id 1). */
    public static RequestPostProcessor student() {
        return as(new SessionUser(1L, "Demo Student", "student@campusbite.test", Role.STUDENT));
    }

    /** Logged in as the demo kitchen worker (user id 2). */
    public static RequestPostProcessor kitchen() {
        return as(new SessionUser(2L, "Demo Kitchen", "kitchen@campusbite.test", Role.KITCHEN));
    }

    /** Logged in as the demo admin (user id 3). */
    public static RequestPostProcessor admin() {
        return as(new SessionUser(3L, "Demo Admin", "admin@campusbite.test", Role.ADMIN));
    }

    /** Not logged in, but with a CSRF token (a real visitor's form has one too). */
    public static RequestPostProcessor anonymous() {
        return csrf();
    }

    /** Logged in as any user. */
    public static RequestPostProcessor as(SessionUser sessionUser) {
        return request -> {
            request.getSession().setAttribute(CurrentUser.SESSION_KEY, sessionUser);
            RequestPostProcessor login = user(sessionUser.getEmail()).roles(sessionUser.getRole().name());
            return csrf().postProcessRequest(login.postProcessRequest(request));
        };
    }
}
