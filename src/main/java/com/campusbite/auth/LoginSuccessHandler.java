package com.campusbite.auth;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import com.campusbite.users.User;
import com.campusbite.users.UserRepository;

/**
 * M1 Authentication & Accounts (owner: Lawk).
 * Runs once after a successful login. It stores our small SessionUser in the session under
 * "user" (as before), so CurrentUser.require(session) in every teammate's controller keeps
 * working unchanged. Then the parent class sends the browser to the page that was asked for
 * before the login (e.g. /orders), or to "/".
 */
@Component
public class LoginSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    private final UserRepository userRepository;

    /** Constructor injection; "/" is where we go when no page was asked for. */
    public LoginSuccessHandler(UserRepository userRepository) {
        this.userRepository = userRepository;
        setDefaultTargetUrl("/");
    }

    /** authentication.getName() is the email the user logged in with. */
    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws ServletException, IOException {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Logged-in user not found"));
        CurrentUser.store(request.getSession(),
                new SessionUser(user.getId(), user.getFullName(), user.getEmail(), user.getRole()));
        super.onAuthenticationSuccess(request, response, authentication);
    }
}
