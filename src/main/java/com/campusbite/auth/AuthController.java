package com.campusbite.auth;

import javax.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import com.campusbite.common.BusinessException;

/**
 * M1 Authentication & Accounts (owner: Lawk).
 * Register, and the login PAGE. Since Week 11 Spring Security itself handles the login
 * form POST and POST /logout (see SecurityConfig), so there are no methods for them here.
 */
@Controller
public class AuthController {

    private final AuthService authService;

    /** Constructor injection: Spring passes the AuthService bean. */
    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** GET /register shows the empty register form. */
    @GetMapping("/register")
    public String showRegisterForm(Model model) {
        model.addAttribute("form", new RegisterForm());
        return "auth/register";
    }

    /**
     * POST /register: validate the form, create the account, then redirect.
     * On any error we return the same page so the user sees the messages.
     */
    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegisterForm form,
                           BindingResult bindingResult, Model model) {
        if (bindingResult.hasErrors()) {
            return "auth/register";
        }
        try {
            authService.register(form);
        } catch (BusinessException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return "auth/register";
        }
        // Post/Redirect/Get: a browser refresh will not submit the form twice
        return "redirect:/login?registered";
    }

    /**
     * GET /login shows the login page. The form posts to /login, where Spring Security's
     * filter checks the email and password. It comes back here with ?error when the login
     * failed, and Spring Security's logout sends the user to the menu.
     */
    @GetMapping("/login")
    public String showLoginForm() {
        return "auth/login";
    }
}
