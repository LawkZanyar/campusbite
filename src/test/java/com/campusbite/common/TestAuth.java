package com.campusbite.common;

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
 * Week 10 version: puts the SessionUser into the request's session, exactly like a real
 * login does. In Week 11 only THIS file changes for Spring Security, so the teammates'
 * tests keep working without changes.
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

    /** Not logged in. (From Week 11 this also adds the CSRF token to POST requests.) */
    public static RequestPostProcessor anonymous() {
        return request -> request;
    }

    /** Logged in as any user. getSession() on a test request creates the session if needed. */
    public static RequestPostProcessor as(SessionUser user) {
        return request -> {
            request.getSession().setAttribute(CurrentUser.SESSION_KEY, user);
            return request;
        };
    }
}
