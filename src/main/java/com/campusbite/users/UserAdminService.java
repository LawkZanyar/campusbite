package com.campusbite.users;

import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.campusbite.common.BusinessException;
import com.campusbite.common.NotFoundException;

/**
 * M2 User & Role Administration (owner: Lawk).
 * What an admin can do with user accounts. Business rule 7: an admin cannot demote or
 * deactivate themselves, and at least one active ADMIN must always exist.
 */
@Service
public class UserAdminService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    /** Constructor injection of the repository and the BCrypt encoder. */
    public UserAdminService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** Users whose name or email contains the search text; blank search = everybody. */
    public List<User> listUsers(String search) {
        return userRepository.findAll(search);
    }

    /**
     * One user.
     *
     * @throws NotFoundException if the id does not exist
     */
    public User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User " + userId + " was not found."));
    }

    /**
     * Creates a KITCHEN or ADMIN account with a temporary password.
     * Rules: role must be KITCHEN or ADMIN (students register themselves),
     * and the email must not be used yet.
     *
     * @throws BusinessException if a rule is broken
     */
    public User createStaff(StaffForm form) {
        if (form.getRole() != Role.KITCHEN && form.getRole() != Role.ADMIN) {
            throw new BusinessException("Staff accounts must be KITCHEN or ADMIN.");
        }
        String email = form.getEmail().trim().toLowerCase();
        if (userRepository.findByEmail(email).isPresent()) {
            throw new BusinessException("An account with this email already exists.");
        }
        String hash = passwordEncoder.encode(form.getTemporaryPassword());
        User user = new User(form.getFullName().trim(), email, hash, form.getRole());
        return userRepository.save(user);
    }

    /**
     * Gives a user a new role.
     * Rule 7: you can't take away your own ADMIN role, and the last active admin
     * can't lose the ADMIN role.
     *
     * @throws BusinessException if rule 7 would be broken
     */
    public void changeRole(Long actorId, Long targetId, Role newRole) {
        User target = getUser(targetId);
        if (actorId.equals(targetId) && newRole != Role.ADMIN) {
            throw new BusinessException("You cannot remove your own admin role.");
        }
        if (isLastActiveAdmin(target) && newRole != Role.ADMIN) {
            throw new BusinessException("There must always be at least one active admin.");
        }
        target.setRole(newRole);
        userRepository.update(target);
    }

    /**
     * Activates or deactivates an account (a deactivated user can't log in).
     * Rule 7: you can't deactivate yourself, nor the last active admin.
     *
     * @throws BusinessException if rule 7 would be broken
     */
    public void setActive(Long actorId, Long targetId, boolean active) {
        User target = getUser(targetId);
        if (!active && actorId.equals(targetId)) {
            throw new BusinessException("You cannot deactivate your own account.");
        }
        if (!active && isLastActiveAdmin(target)) {
            throw new BusinessException("There must always be at least one active admin.");
        }
        target.setActive(active);
        userRepository.update(target);
    }

    /** Helper: true if this user is an active admin and nobody else is. */
    private boolean isLastActiveAdmin(User user) {
        return user.getRole() == Role.ADMIN && user.isActive() && userRepository.countActiveAdmins() <= 1;
    }
}
