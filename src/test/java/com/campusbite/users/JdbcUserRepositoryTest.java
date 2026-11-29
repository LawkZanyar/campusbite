package com.campusbite.users;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/**
 * M2 User & Role Administration (owner: Lawk).
 * Tests the SQL of JdbcUserRepository against H2 (MySQL mode) with our db/ scripts.
 * - @JdbcTest starts only the database part of Spring (DataSource, JdbcTemplate) and
 *   rolls back every test, so tests don't affect each other.
 * - @AutoConfigureTestDatabase(replace = NONE): use the H2 settings from
 *   application-test.properties instead of a default empty database.
 * - @Import adds my repository to this small Spring context.
 */
@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import(JdbcUserRepository.class)
class JdbcUserRepositoryTest {

    @Autowired
    private JdbcUserRepository repository;

    @Test
    void seedHasOneUserPerRoleInTheRightOrder() {
        assertThat(repository.findAll(null)).extracting("email").containsExactly(
                "student@campusbite.test", "kitchen@campusbite.test", "admin@campusbite.test");
        assertThat(repository.findById(1L).get().getRole()).isEqualTo(Role.STUDENT);
    }

    @Test
    void saveSetsTheGeneratedIdAndFindByEmailIgnoresCase() {
        User saved = repository.save(new User("Sara Ali", "sara@uni.edu", "hash", Role.STUDENT));

        assertThat(saved.getId()).isNotNull();
        User found = repository.findByEmail("SARA@uni.edu").get();
        assertThat(found.getFullName()).isEqualTo("Sara Ali");
        assertThat(found.isActive()).isTrue();
        assertThat(found.getCreatedAt()).isNotNull();
    }

    @Test
    void searchMatchesNameOrEmail() {
        assertThat(repository.findAll("KITCHEN")).hasSize(1);
        assertThat(repository.findAll("demo")).hasSize(3);
        assertThat(repository.findAll("nobody")).isEmpty();
    }

    @Test
    void updateChangesRoleAndActive() {
        User student = repository.findById(1L).get();
        student.setRole(Role.KITCHEN);
        student.setActive(false);
        repository.update(student);

        User again = repository.findById(1L).get();
        assertThat(again.getRole()).isEqualTo(Role.KITCHEN);
        assertThat(again.isActive()).isFalse();
    }

    @Test
    void countActiveAdmins() {
        assertThat(repository.countActiveAdmins()).isEqualTo(1);
        assertThat(repository.findByEmail("nobody@x.y")).isEmpty();
    }
}
