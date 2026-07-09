package com.obs.booking.controller;

import com.obs.booking.service.UserService;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AccountController {
    private final UserService userService;

    public AccountController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/account")
    public String account() {
        return "account/index";
    }

    @PostMapping("/account/password")
    public String password(@RequestParam String newPassword, @RequestParam String confirmPassword,
                           Principal principal, RedirectAttributes redirectAttributes) {
        try {
            userService.changePassword(principal.getName(), newPassword, confirmPassword);
            redirectAttributes.addFlashAttribute("success", "Đổi mật khẩu thành công.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/account";
    }
}
