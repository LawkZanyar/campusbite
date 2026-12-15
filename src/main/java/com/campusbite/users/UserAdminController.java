package com.campusbite.users;

import javax.servlet.http.HttpSession;
import javax.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.campusbite.auth.CurrentUser;
import com.campusbite.auth.SessionUser;
import com.campusbite.common.BusinessException;

/**
 * M2 User & Role Administration (owner: Lawk).
 * Admin pages for user accounts: list + search, new staff account, user detail with
 * change role and activate/deactivate. (Only admins will be let in from Week 10.)
 */
@Controller
public class UserAdminController {

    /** The roles an admin may give to a new staff account. */
    private static final Role[] STAFF_ROLES = {Role.KITCHEN, Role.ADMIN};

    private final UserAdminService userAdminService;

    /** Constructor injection of the service. */
    public UserAdminController(UserAdminService userAdminService) {
        this.userAdminService = userAdminService;
    }

    /** GET /admin/users?q=text: the user list with a search box. */
    @GetMapping("/admin/users")
    public String list(@RequestParam(required = false) String q, Model model) {
        model.addAttribute("users", userAdminService.listUsers(q));
        model.addAttribute("q", q);
        return "users/list";
    }

    /** GET /admin/users/new: empty "new staff account" form. */
    @GetMapping("/admin/users/new")
    public String showNewForm(Model model) {
        model.addAttribute("form", new StaffForm());
        model.addAttribute("roles", STAFF_ROLES);
        return "users/new";
    }

    /** POST /admin/users/new: validate, create the account, back to the list. */
    @PostMapping("/admin/users/new")
    public String create(@Valid @ModelAttribute("form") StaffForm form, BindingResult bindingResult,
                         Model model) {
        model.addAttribute("roles", STAFF_ROLES);
        if (bindingResult.hasErrors()) {
            return "users/new";
        }
        try {
            userAdminService.createStaff(form);
        } catch (BusinessException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return "users/new";
        }
        return "redirect:/admin/users?created";
    }

    /** GET /admin/users/5: one user with the role and active forms. */
    @GetMapping("/admin/users/{id}")
    public String detail(@PathVariable Long id, HttpSession session, Model model) {
        SessionUser admin = CurrentUser.require(session);
        model.addAttribute("account", userAdminService.getUser(id));
        model.addAttribute("roles", Role.values());
        model.addAttribute("isMe", admin.getId().equals(id));
        return "users/detail";
    }

    /** POST /admin/users/5/role with role=KITCHEN. Spring converts the text into the Role enum. */
    @PostMapping("/admin/users/{id}/role")
    public String changeRole(@PathVariable Long id, @RequestParam Role role, HttpSession session,
                             RedirectAttributes redirectAttributes) {
        SessionUser admin = CurrentUser.require(session);
        try {
            userAdminService.changeRole(admin.getId(), id, role);
            redirectAttributes.addFlashAttribute("message", "Role changed to " + role + ".");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/users/" + id;
    }

    /** POST /admin/users/5/active with active=false (deactivate) or true (activate). */
    @PostMapping("/admin/users/{id}/active")
    public String setActive(@PathVariable Long id, @RequestParam boolean active, HttpSession session,
                            RedirectAttributes redirectAttributes) {
        SessionUser admin = CurrentUser.require(session);
        try {
            userAdminService.setActive(admin.getId(), id, active);
            redirectAttributes.addFlashAttribute("message", active ? "Account activated." : "Account deactivated.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/users/" + id;
    }
}
