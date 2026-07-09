package com.obs.booking.controller;

import com.obs.booking.entity.OrderStatus;
import com.obs.booking.repository.OrderItemRepository;
import com.obs.booking.repository.TicketOrderRepository;
import com.obs.booking.service.BookingService;
import java.security.Principal;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class DeliveryController {
    private final TicketOrderRepository orders;
    private final OrderItemRepository orderItems;
    private final BookingService bookingService;

    public DeliveryController(TicketOrderRepository orders, OrderItemRepository orderItems, BookingService bookingService) {
        this.orders = orders;
        this.orderItems = orderItems;
        this.bookingService = bookingService;
    }

    @GetMapping("/delivery")
    public String delivery(Model model, Principal principal) {
        model.addAttribute("orders", orders.findAssignedOrders(principal.getName(), List.of(OrderStatus.DELIVERING)));
        return "delivery/index";
    }

    @GetMapping("/delivery/{orderId}/ticket")
    public String ticket(@PathVariable Long orderId, Model model, Principal principal) {
        var order = orders.findById(orderId).orElseThrow();
        if (order.getDeliveryStaff() == null || !order.getDeliveryStaff().getUsername().equals(principal.getName())) {
            throw new IllegalArgumentException("Don hang khong thuoc phan cong cua ban.");
        }
        if (order.getStatus() != OrderStatus.DELIVERING) {
            throw new IllegalArgumentException("Chi co the in ve cho don dang giao.");
        }
        model.addAttribute("order", order);
        model.addAttribute("items", orderItems.findWithSeatsByOrderId(orderId));
        return "delivery/ticket";
    }

    @PostMapping("/delivery/{orderId}/delivered")
    public String delivered(@PathVariable Long orderId, Principal principal, RedirectAttributes redirectAttributes) {
        try {
            bookingService.markDelivered(principal.getName(), orderId);
            redirectAttributes.addFlashAttribute("success", "Đã cập nhật đơn hàng thành đã giao.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/delivery";
    }

    @PostMapping("/delivery/{orderId}/cancel")
    public String cancel(@PathVariable Long orderId, Principal principal, RedirectAttributes redirectAttributes) {
        try {
            bookingService.cancelDelivery(principal.getName(), orderId);
            redirectAttributes.addFlashAttribute("success", "Đã hủy đơn và trả ghế về còn trống.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/delivery";
    }
}
