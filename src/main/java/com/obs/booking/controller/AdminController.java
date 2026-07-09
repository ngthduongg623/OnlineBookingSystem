package com.obs.booking.controller;

import com.obs.booking.service.AdminService;
import com.obs.booking.service.UserService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@Validated
public class AdminController {
    private final AdminService adminService;
    private final UserService userService;

    public AdminController(AdminService adminService, UserService userService) {
        this.adminService = adminService;
        this.userService = userService;
    }

    @GetMapping("/admin")
    public String admin(Model model) {
        model.addAttribute("orders", adminService.cashOrders());
        model.addAttribute("staff", userService.deliveryStaff());
        model.addAttribute("showtimeForm", new ShowtimeForm());
        model.addAttribute("report", adminService.report(LocalDate.now().withDayOfMonth(1), LocalDate.now()));
        return "admin/index";
    }

    @PostMapping("/admin/orders/{orderId}/assign/{staffId}")
    public String assign(@PathVariable Long orderId, @PathVariable Long staffId, RedirectAttributes redirectAttributes) {
        try {
            adminService.assignDelivery(orderId, staffId);
            redirectAttributes.addFlashAttribute("success", "Đã phân công nhân viên giao vé.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin";
    }

    @PostMapping("/admin/orders/{orderId}/fund")
    public String fund(@PathVariable Long orderId, RedirectAttributes redirectAttributes) {
        try {
            adminService.confirmFund(orderId);
            redirectAttributes.addFlashAttribute("success", "Đã xác nhận nộp quỹ.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin";
    }

    @PostMapping("/admin/showtimes")
    public String createShowtime(@ModelAttribute ShowtimeForm form, RedirectAttributes redirectAttributes) {
        try {
            adminService.createProgramAndShowtime(form.title, form.venue, form.description, form.startsAt,
                    form.basePrice, form.discountPercent);
            redirectAttributes.addFlashAttribute("success", "Đã tạo suất diễn và 200 ghế.");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", "Không tạo được suất diễn: " + ex.getMessage());
        }
        return "redirect:/admin";
    }

    @GetMapping("/admin/report")
    public String report(@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                         Model model) {
        LocalDate safeFrom = from == null ? LocalDate.now().withDayOfMonth(1) : from;
        LocalDate safeTo = to == null ? LocalDate.now() : to;
        model.addAttribute("report", adminService.report(safeFrom, safeTo));
        return "admin/report";
    }

    public static class ShowtimeForm {
        @NotBlank
        public String title;

        @NotBlank
        public String venue;

        @NotBlank
        public String description;

        @NotNull
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
        public LocalDateTime startsAt = LocalDateTime.now().plusDays(7).withSecond(0).withNano(0);

        @NotNull
        public BigDecimal basePrice = BigDecimal.valueOf(350000);

        @Min(0)
        @Max(100)
        public int discountPercent;
    }
}
