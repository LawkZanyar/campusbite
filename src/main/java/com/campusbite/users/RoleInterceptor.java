package com.campusbite.users;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.campusbite.auth.CurrentUser;
import com.campusbite.auth.SessionUser;

/**
 * M2 User & Role Administration (owner: Lawk).
 * Runs after LoginInterceptor, so somebody IS logged in. It checks that the user's ROLE
 * may open the URL ("each role opens only its own pages"):
 *   /admin/**   -> ADMIN only
 *   /kitchen/** -> KITCHEN or ADMIN
 *   the student pages (cart, checkout, my orders, cancel, reviews) -> STUDENT only
 * Otherwise it answers 403 Forbidden, which shows templates/error/403.html.
 */
@Component
public class RoleInterceptor implements HandlerInterceptor {

    /** The URL patterns this interceptor guards (used by AuthWebConfig). */
    public static final String[] GUARDED_PATHS = {
        "/admin/**", "/kitchen/**",
        "/cart/**", "/checkout/**", "/orders", "/orders/*/cancel",
        "/reviews/**", "/menu/items/*/review"
    };

    /** Returns true if the role may continue, false after sending 403. */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        SessionUser user = CurrentUser.get(request.getSession());
        String path = request.getRequestURI().substring(request.getContextPath().length());
        boolean allowed;
        if (path.startsWith("/admin")) {
            allowed = user != null && user.isAdmin();
        } else if (path.startsWith("/kitchen")) {
            allowed = user != null && user.isStaff();
        } else {
            allowed = user != null && user.isStudent();      // every other guarded path is a student page
        }
        if (!allowed) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
        }
        return allowed;
    }
}
