package com.campusbite.users;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.campusbite.common.BusinessException;

/**
 * M2 User & Role Administration (owner: Lawk).
 * Unit tests for listing users and creating staff accounts.
 */
class UserAdminServiceTest {

    private InMemoryUserRepository repository;
    private UserAdminService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryUserRepository();
        service = new UserAdminService(repository, new BCryptPasswordEncoder());
    }

    private StaffForm staff(String email, Role role) {
        StaffForm form = new StaffForm();
        form.setFullName("New Cook");
        form.setEmail(email);
        form.setRole(role);
        form.setTemporaryPassword("Temp1234");
        return form;
    }

    @Test
    void searchFindsByNameOrEmailIgnoringCase() {
        List<User> found = service.listUsers("KITCHEN");

        assertThat(found).hasSize(1);
        assertThat(found.get(0).getEmail()).isEqualTo("kitchen@campusbite.test");
        assertThat(service.listUsers("  ")).hasSize(3);
    }

    @Test
    void createStaffSavesKitchenAccount() {
        User created = service.createStaff(staff("Cook@CampusBite.test", Role.KITCHEN));

        assertThat(created.getId()).isEqualTo(4L);
        assertThat(created.getRole()).isEqualTo(Role.KITCHEN);
        assertThat(created.getEmail()).isEqualTo("cook@campusbite.test");
        assertThat(created.isActive()).isTrue();
    }

    @Test
    void createStaffRejectsStudentRole() {
        assertThatThrownBy(() -> service.createStaff(staff("x@campusbite.test", Role.STUDENT)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("KITCHEN or ADMIN");
    }

    @Test
    void createStaffRejectsDuplicateEmail() {
        assertThatThrownBy(() -> service.createStaff(staff("admin@campusbite.test", Role.ADMIN)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already exists");
    }

    // ---------- business rule 7 (demo users: 1 student, 2 kitchen, 3 admin) ----------

    @Test
    void adminCanChangeAnotherUsersRole() {
        service.changeRole(3L, 2L, Role.ADMIN);

        assertThat(service.getUser(2L).getRole()).isEqualTo(Role.ADMIN);
    }

    @Test
    void adminCannotDemoteThemselves() {
        service.changeRole(3L, 2L, Role.ADMIN);          // even with a second admin

        assertThatThrownBy(() -> service.changeRole(3L, 3L, Role.KITCHEN))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("your own admin role");
    }

    @Test
    void lastActiveAdminCannotBeDemotedByAnotherAdmin() {
        service.changeRole(3L, 2L, Role.ADMIN);          // user 2 becomes admin
        service.setActive(2L, 3L, false);                 // user 2 deactivates admin 3 -> 2 is the only active admin

        assertThatThrownBy(() -> service.changeRole(3L, 2L, Role.STUDENT))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("at least one active admin");
    }

    @Test
    void adminCannotDeactivateThemselves() {
        assertThatThrownBy(() -> service.setActive(3L, 3L, false))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("your own account");
        assertThat(service.getUser(3L).isActive()).isTrue();
    }

    @Test
    void deactivateAndActivateAStudent() {
        service.setActive(3L, 1L, false);
        assertThat(service.getUser(1L).isActive()).isFalse();

        service.setActive(3L, 1L, true);
        assertThat(service.getUser(1L).isActive()).isTrue();
    }

    @Test
    void unknownUserIsNotFound() {
        assertThatThrownBy(() -> service.changeRole(3L, 99L, Role.KITCHEN))
                .isInstanceOf(com.campusbite.common.NotFoundException.class);
    }
}
