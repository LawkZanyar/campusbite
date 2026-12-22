package com.campusbite.auth;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.campusbite.users.User;
import com.campusbite.users.UserRepository;

/**
 * M1 Authentication & Accounts (owner: Lawk).
 * Tells Spring Security how to find a user at login. Spring Security then compares the typed
 * password with the stored hash using our BCrypt PasswordEncoder bean (PasswordConfig).
 */
@Service
public class AppUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    /** Constructor injection of the UserRepository (M2 contract). */
    public AppUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Called by Spring Security with the email typed on the login page.
     * Role STUDENT becomes the authority "ROLE_STUDENT"; a deactivated account is "disabled",
     * so Spring Security refuses the login.
     *
     * @throws UsernameNotFoundException if no user has this email (login fails)
     */
    @Override
    public UserDetails loadUserByUsername(String email) {
        User user = userRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new UsernameNotFoundException("No user with this email"));
        return org.springframework.security.core.userdetails.User
                .withUsername(user.getEmail())
                .password(user.getPasswordHash())
                .roles(user.getRole().name())
                .disabled(!user.isActive())
                .build();
    }
}
