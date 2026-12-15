package com.campusbite.auth;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.campusbite.users.RoleInterceptor;

/**
 * M1 Authentication & Accounts (owner: Lawk).
 * Registers the two interceptors with Spring MVC, in this order:
 *   1. LoginInterceptor for everything except the public pages
 *   2. RoleInterceptor for the pages that need a particular role
 */
@Configuration
public class AuthWebConfig implements WebMvcConfigurer {

    /** Pages anyone may open without logging in. */
    private static final String[] PUBLIC_PATHS = {
        "/", "/menu", "/menu/clear-filters", "/menu/items/*",
        "/login", "/register", "/error",
        "/css/**", "/js/**", "/images/**", "/favicon.ico"
    };

    private final LoginInterceptor loginInterceptor;
    private final RoleInterceptor roleInterceptor;

    /** Both interceptors are @Component beans, injected here. */
    public AuthWebConfig(LoginInterceptor loginInterceptor, RoleInterceptor roleInterceptor) {
        this.loginInterceptor = loginInterceptor;
        this.roleInterceptor = roleInterceptor;
    }

    /** Spring calls this once at start-up. Interceptors run in the order they are added. */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(loginInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(PUBLIC_PATHS);
        registry.addInterceptor(roleInterceptor)
                .addPathPatterns(RoleInterceptor.GUARDED_PATHS);
    }
}
