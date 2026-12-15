package com.campusbite.menu;

import static org.assertj.core.api.Assertions.assertThat;

import javax.servlet.http.Cookie;

import org.junit.jupiter.api.Test;

/**
 * M3 Menu Catalogue (owner: Pasha).
 * The remembered menu filter: cookie text in both directions, and broken cookies.
 */
class MenuFilterTest {

    @Test
    void writesAndReadsCategoryAndVeg() {
        MenuFilter filter = new MenuFilter(3L, true);
        assertThat(filter.toCookieValue()).isEqualTo("3|1");

        MenuFilter back = MenuFilter.fromCookie("3|1");
        assertThat(back.getCategory()).isEqualTo(3L);
        assertThat(back.isVeg()).isTrue();
    }

    @Test
    void noCategoryIsAnEmptyFirstPart() {
        assertThat(new MenuFilter(null, false).toCookieValue()).isEqualTo("|0");
        assertThat(MenuFilter.fromCookie("|1").getCategory()).isNull();
        assertThat(MenuFilter.fromCookie("|1").isVeg()).isTrue();
    }

    @Test
    void brokenOrMissingCookieMeansNoFilter() {
        assertThat(MenuFilter.fromCookie(null).getCategory()).isNull();
        assertThat(MenuFilter.fromCookie("abc|x").getCategory()).isNull();
        assertThat(MenuFilter.fromCookie("abc|x").isVeg()).isFalse();
    }

    @Test
    void cookieLastsThirtyDaysAndIsHttpOnly() {
        Cookie cookie = new MenuFilter(2L, false).toCookie();

        assertThat(cookie.getName()).isEqualTo("menuFilter");
        assertThat(cookie.getMaxAge()).isEqualTo(2592000);
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(MenuFilter.deleteCookie().getMaxAge()).isZero();
    }
}
