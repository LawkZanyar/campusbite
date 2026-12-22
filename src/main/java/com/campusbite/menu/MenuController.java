package com.campusbite.menu;

import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import com.campusbite.auth.CurrentUser;

/**
 * M3 Menu Catalogue (owner: Pasha).
 * The public menu pages. Anyone can open them, logged in or not.
 */
@Controller
public class MenuController {

    private final MenuService menuService;
    private final ReviewService reviewService;

    /** Constructor injection of my two services. */
    public MenuController(MenuService menuService, ReviewService reviewService) {
        this.menuService = menuService;
        this.reviewService = reviewService;
    }

    /**
     * GET /menu?category=2&amp;veg=true&amp;q=chicken&amp;sort=price_asc
     * All parameters are optional. If none is given, the filter remembered in the
     * "menuFilter" cookie is used; if a filter IS given, it is saved in that cookie.
     * veg is a Boolean (not boolean) so we can tell "not sent" (null) from "false".
     */
    @GetMapping("/menu")
    public String list(@RequestParam(required = false) Long category,
                       @RequestParam(required = false) Boolean veg,
                       @RequestParam(required = false) String q,
                       @RequestParam(defaultValue = "name") String sort,
                       @CookieValue(value = MenuFilter.COOKIE_NAME, required = false) String savedFilter,
                       HttpServletResponse response, Model model) {
        MenuFilter filter;
        if (category == null && veg == null && q == null) {
            filter = MenuFilter.fromCookie(savedFilter);
        } else {
            filter = new MenuFilter(category, Boolean.TRUE.equals(veg));
            response.addCookie(filter.toCookie());
        }
        String search = (q == null || q.isBlank()) ? null : q.trim();
        model.addAttribute("menu", menuService.getMenuGrouped(filter.getCategory(), filter.isVeg(), search, sort));
        model.addAttribute("categories", menuService.findAllCategories());
        model.addAttribute("selectedCategory", filter.getCategory());
        model.addAttribute("veg", filter.isVeg());
        model.addAttribute("q", search);
        model.addAttribute("sort", sort);
        return "menu/list";
    }

    /** GET /menu/clear-filters: forget the remembered filter and show the whole menu. */
    @GetMapping("/menu/clear-filters")
    public String clearFilters(HttpServletResponse response) {
        response.addCookie(MenuFilter.deleteCookie());
        return "redirect:/menu";
    }

    /**
     * GET /menu/items/5 - the detail page of one item with its reviews.
     * An unknown id makes findById throw NotFoundException, shown as our 404 page.
     */
    @GetMapping("/menu/items/{id}")
    public String detail(@PathVariable Long id, HttpSession session, Model model) {
        model.addAttribute("item", menuService.findById(id));
        model.addAttribute("reviews", reviewService.getItemReviews(id, CurrentUser.get(session)));
        return "menu/detail";
    }
}
