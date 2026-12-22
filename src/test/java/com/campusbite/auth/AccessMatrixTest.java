package com.campusbite.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.campusbite.common.TestAuth;

/**
 * M1/M2 (owner: Lawk).
 * The whole access matrix in one parameterized test: every page group x every role.
 * Each CSV line is one test run: URL, who, expected result
 *   OK    = 200 (page shown)
 *   LOGIN = redirect to the login page
 *   DENY  = 403 Forbidden
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AccessMatrixTest {

    @Autowired
    private MockMvc mockMvc;

    @ParameterizedTest(name = "{1} GET {0} -> {2}")
    @CsvSource({
        // public pages
        "/menu,            anonymous, OK",
        "/menu/items/1,    anonymous, OK",
        "/login,           anonymous, OK",
        "/register,        anonymous, OK",
        // logged-in pages (any role)
        "/profile,         anonymous, LOGIN",
        "/profile,         student,   OK",
        "/profile,         kitchen,   OK",
        "/profile,         admin,     OK",
        // student pages
        "/cart,            anonymous, LOGIN",
        "/cart,            student,   OK",
        "/cart,            kitchen,   DENY",
        "/cart,            admin,     DENY",
        "/orders,          student,   OK",
        "/orders,          kitchen,   DENY",
        "/reviews/mine,    student,   OK",
        "/reviews/mine,    admin,     DENY",
        // kitchen pages
        "/kitchen,         anonymous, LOGIN",
        "/kitchen,         student,   DENY",
        "/kitchen,         kitchen,   OK",
        "/kitchen,         admin,     OK",
        "/kitchen/stock,   student,   DENY",
        "/kitchen/stock,   kitchen,   OK",
        // admin pages
        "/admin/users,     anonymous, LOGIN",
        "/admin/users,     student,   DENY",
        "/admin/users,     kitchen,   DENY",
        "/admin/users,     admin,     OK",
        "/admin/items,     kitchen,   DENY",
        "/admin/items,     admin,     OK",
        "/admin/slots,     kitchen,   DENY",
        "/admin/slots,     admin,     OK",
        "/admin/reports,   kitchen,   DENY",
        "/admin/reports,   admin,     OK"
    })
    void eachRoleOpensOnlyItsOwnPages(String url, String who, String expected) throws Exception {
        MockHttpServletRequestBuilder request = get(url);
        if ("student".equals(who)) {
            request.with(TestAuth.student());
        } else if ("kitchen".equals(who)) {
            request.with(TestAuth.kitchen());
        } else if ("admin".equals(who)) {
            request.with(TestAuth.admin());
        }
        MvcResult result = mockMvc.perform(request).andReturn();
        int status = result.getResponse().getStatus();

        if ("OK".equals(expected)) {
            assertThat(status).isEqualTo(200);
        } else if ("DENY".equals(expected)) {
            assertThat(status).isEqualTo(403);
        } else {
            assertThat(status).isEqualTo(302);
            assertThat(result.getResponse().getRedirectedUrl()).endsWith("/login");
        }
    }
}
