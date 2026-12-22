package com.campusbite.auth;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.campusbite.common.BusinessException;
import com.campusbite.common.NotFoundException;
import com.campusbite.users.Role;
import com.campusbite.users.User;
import com.campusbite.users.UserRepository;

/**
 * M1 Authentication & Accounts (owner: Lawk).
 * Business rules for accounts: register, edit my profile, change my password.
 * (Logging in is done by Spring Security since Week 11, see SecurityConfig and
 * AppUserDetailsService.) Controllers never hash passwords themselves; they call this service.
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    /** Spring passes in the repository for the active profile and the BCrypt encoder. */
    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Creates a new STUDENT account.
     * Rules: both passwords must match and the email must not be used yet
     * (case-insensitive). The password is stored only as a BCrypt hash.
     *
     * @throws BusinessException with a readable message if a rule is broken
     */
    public User register(RegisterForm form) {
        if (!form.getPassword().equals(form.getConfirmPassword())) {
            throw new BusinessException("The two passwords do not match.");
        }
        String email = form.getEmail().trim().toLowerCase();
        if (userRepository.findByEmail(email).isPresent()) {
            throw new BusinessException("An account with this email already exists.");
        }
        String hash = passwordEncoder.encode(form.getPassword());
        User user = new User(form.getFullName().trim(), email, hash, Role.STUDENT);
        return userRepository.save(user);
    }

    /**
     * Loads one user.
     *
     * @throws NotFoundException if the id does not exist
     */
    public User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User " + userId + " was not found."));
    }

    /** Saves a new full name for the logged-in user (the profile page). */
    public void updateProfile(Long userId, ProfileForm form) {
        User user = getUser(userId);
        user.setFullName(form.getFullName().trim());
        userRepository.update(user);
    }

    /**
     * Changes the password of the logged-in user.
     * Rules: the current password must be right (so somebody at an unlocked computer can't
     * take over the account), the new one must be different and typed the same twice.
     *
     * @throws BusinessException if a rule is broken
     */
    public void changePassword(Long userId, PasswordForm form) {
        User user = getUser(userId);
        if (!passwordEncoder.matches(form.getCurrentPassword(), user.getPasswordHash())) {
            throw new BusinessException("Your current password is not correct.");
        }
        if (form.getNewPassword().equals(form.getCurrentPassword())) {
            throw new BusinessException("The new password must be different from the current one.");
        }
        if (!form.getNewPassword().equals(form.getConfirmNewPassword())) {
            throw new BusinessException("The two new passwords do not match.");
        }
        user.setPasswordHash(passwordEncoder.encode(form.getNewPassword()));
        userRepository.update(user);
    }
}
