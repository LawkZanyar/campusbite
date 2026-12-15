package com.campusbite.menu;

import javax.servlet.http.Cookie;

/**
 * M3 Menu Catalogue (owner: Pasha).
 * The menu filter the student chose (category + vegetarian), and how it is remembered
 * in a cookie for 30 days. Cookie text format: "categoryId|vegFlag", e.g. "3|1" or "|0".
 */
public class MenuFilter {

    /** Name of the cookie in the browser. */
    public static final String COOKIE_NAME = "menuFilter";
    /** 30 days in seconds (cookie max age is given in seconds). */
    public static final int THIRTY_DAYS = 30 * 24 * 60 * 60;

    private final Long category;
    private final boolean veg;

    /** @param category the chosen category id, or null for all */
    public MenuFilter(Long category, boolean veg) {
        this.category = category;
        this.veg = veg;
    }

    /**
     * Reads the cookie text. Anything broken or tampered (e.g. "abc|x") simply gives
     * "no filter" instead of an error page.
     */
    public static MenuFilter fromCookie(String value) {
        if (value == null || value.isBlank()) {
            return new MenuFilter(null, false);
        }
        String[] parts = value.split("\\|", -1);     // -1 keeps an empty first part ("|1")
        Long category = null;
        try {
            if (!parts[0].isEmpty()) {
                category = Long.valueOf(parts[0]);
            }
        } catch (NumberFormatException ex) {
            category = null;
        }
        boolean veg = parts.length > 1 && "1".equals(parts[1]);
        return new MenuFilter(category, veg);
    }

    /** The text we store in the cookie, e.g. "3|1". */
    public String toCookieValue() {
        return (category == null ? "" : category.toString()) + "|" + (veg ? "1" : "0");
    }

    /**
     * A cookie that remembers this filter for 30 days. HttpOnly = JavaScript can't read it;
     * path "/" = the browser sends it with every request to our site.
     */
    public Cookie toCookie() {
        Cookie cookie = new Cookie(COOKIE_NAME, toCookieValue());
        cookie.setMaxAge(THIRTY_DAYS);
        cookie.setHttpOnly(true);
        cookie.setPath("/");
        return cookie;
    }

    /** A cookie that tells the browser to delete ours (max age 0). */
    public static Cookie deleteCookie() {
        Cookie cookie = new Cookie(COOKIE_NAME, "");
        cookie.setMaxAge(0);
        cookie.setHttpOnly(true);
        cookie.setPath("/");
        return cookie;
    }

    public Long getCategory() { return category; }
    public boolean isVeg() { return veg; }
}
