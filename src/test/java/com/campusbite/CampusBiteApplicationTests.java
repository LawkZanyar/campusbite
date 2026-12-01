package com.campusbite;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * SHARED FILE (owner: Lawk).
 * Starts the whole Spring application once, on the H2 test database (profile "test").
 * If any bean is missing or misconfigured (for example a Jdbc...Repository that was not
 * merged yet, or two classes for the same URL), this test fails.
 */
@SpringBootTest
@ActiveProfiles("test")
class CampusBiteApplicationTests {

    @Test
    void contextLoads() {
        // nothing to do: the test passes if the application starts
    }
}
