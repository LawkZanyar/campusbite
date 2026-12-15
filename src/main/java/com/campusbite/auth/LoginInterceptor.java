package com.campusbite.auth;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * M1 Authentication & Accounts (owner: Lawk).
 * Runs BEFORE the controller of every protected URL (AuthWebConfig decides which URLs).
 * If nobody is logged in, it sends the browser to /login and stops the request.
 */
@Component
public class LoginInterceptor implements HandlerInterceptor {

    /**
     * Returns true = continue to the controller; false = stop here (we already redirected).
     * For a GET we remember the page in ?next=... so the user lands there after logging in.
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        HttpSession session = request.getSession(false);       // false: don't create one
        if (session != null && CurrentUser.get(session) != null) {
            return true;
        }
        String target = request.getContextPath() + "/login";
        if ("GET".equals(request.getMethod())) {
            String path = request.getRequestURI().substring(request.getContextPath().length());
            if (request.getQueryString() != null) {
                path = path + "?" + request.getQueryString();
            }
            target = target + "?next=" + URLEncoder.encode(path, StandardCharsets.UTF_8);
        }
        response.sendRedirect(target);
        return false;
    }
}
