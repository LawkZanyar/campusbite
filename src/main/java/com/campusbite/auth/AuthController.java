package com.campusbite.auth;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import javax.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.campusbite.common.BusinessException;

/**
 * M1 Authentication & Accounts (owner: Lawk).
 * Register, log in and log out.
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
     * GET /login shows the login form (with a success note after registering).
     * "next" is the page the LoginInterceptor stopped us at, e.g. /orders.
     */
    @GetMapping("/login")
    public String showLoginForm(@RequestParam(required = false) String next, Model model) {
        model.addAttribute("form", new LoginForm());
        model.addAttribute("next", next);
        return "auth/login";
    }

    /**
     * POST /login: check the email and password; on success remember the user in the
     * session. changeSessionId() gives the session a NEW id at login, so an id an
     * attacker planted before login becomes useless (session fixation).
     * Afterwards we go to "next" if it is a safe page of OUR site, else to the home page.
     */
    @PostMapping("/login")
    public String login(@Valid @ModelAttribute("form") LoginForm form, BindingResult bindingResult,
                        @RequestParam(required = false) String next,
                        HttpServletRequest request, Model model) {
        model.addAttribute("next", next);
        if (bindingResult.hasErrors()) {
            return "auth/login";
        }
        SessionUser user;
        try {
            user = authService.login(form.getEmail(), form.getPassword());
        } catch (BusinessException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return "auth/login";
        }
        HttpSession session = request.getSession();   // make sure a session exists
        request.changeSessionId();
        CurrentUser.store(session, user);
        return "redirect:" + (isSafeNext(next) ? next : "/");
    }

    /**
     * Only a path on THIS site is safe: it starts with "/" but not "//" or "/\".
     * "//evil.com" would send the user to another website after logging in (open redirect).
     */
    static boolean isSafeNext(String next) {
        return next != null && next.startsWith("/") && !next.startsWith("//") && !next.startsWith("/\\");
    }

    /** POST /logout: throw the whole session away (user, cart, ...) and go to the menu. */
    @PostMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/menu";
    }
}
