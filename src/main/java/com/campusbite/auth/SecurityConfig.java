package com.campusbite.auth;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * M1 Authentication & Accounts (owner: Lawk).
 * Spring Security replaces our two interceptors. The SecurityFilterChain is a chain of
 * servlet FILTERS that runs before Spring MVC for every request. It
 *  - checks the URL rules below (who may open what),
 *  - handles the login form POST (/login) and the logout POST (/logout),
 *  - keeps the logged-in user in the session,
 *  - checks the CSRF token on every POST (on by default).
 * Boot 2.7 style: a @Bean SecurityFilterChain (no WebSecurityConfigurerAdapter).
 */
@Configuration
public class SecurityConfig {

    /** Pages anyone may open without logging in. */
    private static final String[] PUBLIC_PATHS = {
        "/", "/menu", "/menu/clear-filters", "/menu/items/*",
        "/login", "/register", "/error",
        "/css/**", "/js/**", "/images/**", "/favicon.ico"
    };

    /** Pages only students use (cart, checkout, my orders, cancel, reviews). */
    private static final String[] STUDENT_PATHS = {
        "/cart/**", "/checkout/**", "/orders", "/orders/*/cancel",
        "/reviews/**", "/menu/items/*/review"
    };

    /**
     * The rules are checked from top to bottom; the first one that matches wins.
     * hasRole("ADMIN") checks the authority "ROLE_ADMIN" that AppUserDetailsService gives.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, LoginSuccessHandler successHandler)
            throws Exception {
        http.authorizeHttpRequests(auth -> auth
                .antMatchers(PUBLIC_PATHS).permitAll()
                .antMatchers("/admin/**").hasRole("ADMIN")
                .antMatchers("/kitchen/**").hasAnyRole("KITCHEN", "ADMIN")
                .antMatchers(STUDENT_PATHS).hasRole("STUDENT")
                .anyRequest().authenticated());

        http.formLogin(form -> form
                .loginPage("/login")                 // our own page (GET /login in AuthController)
                .usernameParameter("email")          // the input is called "email", not "username"
                .passwordParameter("password")
                .successHandler(successHandler)      // also stores our SessionUser in the session
                .failureUrl("/login?error")
                .permitAll());

        http.logout(logout -> logout
                .logoutUrl("/logout")                // POST with CSRF token (our nav form)
                .logoutSuccessUrl("/menu")
                .permitAll());

        // CSRF protection stays ON (the default): every POST must carry the hidden _csrf token,
        // which Thymeleaf adds automatically to forms written with th:action.
        return http.build();
    }
}
