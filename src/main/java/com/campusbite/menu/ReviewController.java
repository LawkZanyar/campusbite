package com.campusbite.menu;

import java.util.Optional;

import javax.servlet.http.HttpSession;
import javax.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.campusbite.auth.CurrentUser;
import com.campusbite.auth.SessionUser;
import com.campusbite.common.BusinessException;

/**
 * M3 Menu Catalogue (owner: Pasha).
 * Write / edit a review, "My reviews", delete my review.
 */
@Controller
public class ReviewController {

    private final ReviewService reviewService;
    private final MenuService menuService;

    /** Constructor injection of both services. */
    public ReviewController(ReviewService reviewService, MenuService menuService) {
        this.reviewService = reviewService;
        this.menuService = menuService;
    }

    /** GET /menu/items/5/review: the form, filled in if I already reviewed this item. */
    @GetMapping("/menu/items/{id}/review")
    public String showForm(@PathVariable Long id, HttpSession session, Model model,
                           RedirectAttributes redirectAttributes) {
        SessionUser user = CurrentUser.require(session);
        MenuItem item = menuService.findById(id);
        if (!reviewService.canReview(user, id)) {
            redirectAttributes.addFlashAttribute("cartError", "You can only review items you have picked up.");
            return "redirect:/menu/items/" + id;
        }
        ReviewForm form = new ReviewForm();
        Optional<Review> mine = reviewService.findMyReview(user.getId(), id);
        if (mine.isPresent()) {
            form.setRating(mine.get().getRating());
            form.setComment(mine.get().getComment());
        }
        model.addAttribute("form", form);
        model.addAttribute("item", item);
        return "menu/review-form";
    }

    /** POST /menu/items/5/review: validate and save (insert or update). */
    @PostMapping("/menu/items/{id}/review")
    public String save(@PathVariable Long id, @Valid @ModelAttribute("form") ReviewForm form,
                       BindingResult bindingResult, HttpSession session, Model model) {
        SessionUser user = CurrentUser.require(session);
        if (bindingResult.hasErrors()) {
            model.addAttribute("item", menuService.findById(id));
            return "menu/review-form";
        }
        try {
            reviewService.saveReview(user, id, form);
        } catch (BusinessException ex) {
            model.addAttribute("item", menuService.findById(id));
            model.addAttribute("errorMessage", ex.getMessage());
            return "menu/review-form";
        }
        return "redirect:/menu/items/" + id + "?reviewed";
    }

    /** GET /reviews/mine: all my reviews with Edit and Delete. */
    @GetMapping("/reviews/mine")
    public String myReviews(HttpSession session, Model model) {
        SessionUser user = CurrentUser.require(session);
        model.addAttribute("reviews", reviewService.findMyReviews(user.getId()));
        return "menu/my-reviews";
    }

    /** POST /reviews/12/delete: deletes it only if it is mine (otherwise 404). */
    @PostMapping("/reviews/{id}/delete")
    public String delete(@PathVariable Long id, HttpSession session) {
        SessionUser user = CurrentUser.require(session);
        reviewService.deleteReview(user.getId(), id);
        return "redirect:/reviews/mine?deleted";
    }
}
