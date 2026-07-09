package com.obs.booking.controller;

import com.obs.booking.entity.PaymentMethod;
import com.obs.booking.repository.OrderItemRepository;
import com.obs.booking.repository.ShowtimeRepository;
import com.obs.booking.repository.TicketOrderRepository;
import com.obs.booking.service.BookingRequest;
import com.obs.booking.service.BookingService;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class BookingController {
    private final BookingService bookingService;
    private final ShowtimeRepository showtimes;
    private final TicketOrderRepository orders;
    private final OrderItemRepository orderItems;

    public BookingController(BookingService bookingService, ShowtimeRepository showtimes,
                             TicketOrderRepository orders, OrderItemRepository orderItems) {
        this.bookingService = bookingService;
        this.showtimes = showtimes;
        this.orders = orders;
        this.orderItems = orderItems;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("showtimes", bookingService.activeShowtimes());
        return "booking/home";
    }

    @GetMapping("/booking/{showtimeId}")
    public String booking(@PathVariable Long showtimeId, Model model) {
        BookingRequest request = new BookingRequest();
        request.setShowtimeId(showtimeId);
        request.setPaymentMethod(PaymentMethod.CREDIT_CARD);
        model.addAttribute("request", request);
        model.addAttribute("showtime", showtimes.findById(showtimeId).orElseThrow());
        model.addAttribute("seats", bookingService.seatsForShowtime(showtimeId));
        model.addAttribute("paymentMethods", PaymentMethod.values());
        return "booking/showtime";
    }

    @PostMapping("/booking")
    public String createBooking(@Valid @ModelAttribute("request") BookingRequest request, BindingResult bindingResult,
                                Principal principal, Model model, RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("showtime", showtimes.findById(request.getShowtimeId()).orElseThrow());
            model.addAttribute("seats", bookingService.seatsForShowtime(request.getShowtimeId()));
            model.addAttribute("paymentMethods", PaymentMethod.values());
            return "booking/showtime";
        }
        try {
            var order = bookingService.createOrder(principal.getName(), request);
            redirectAttributes.addFlashAttribute("success", "Đặt vé thành công. Mã đơn hàng: #" + order.getId());
            return "redirect:/orders";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("showtime", showtimes.findById(request.getShowtimeId()).orElseThrow());
            model.addAttribute("seats", bookingService.seatsForShowtime(request.getShowtimeId()));
            model.addAttribute("paymentMethods", PaymentMethod.values());
            return "booking/showtime";
        }
    }

    @GetMapping("/orders")
    public String orders(Model model, Principal principal) {
        model.addAttribute("orders", orders.findCustomerOrders(principal.getName()));
        return "booking/orders";
    }

    @GetMapping("/orders/{orderId}")
    public String orderDetail(@PathVariable Long orderId, Model model, Principal principal) {
        var order = orders.findById(orderId).orElseThrow();
        if (!order.getCustomer().getUsername().equals(principal.getName())) {
            throw new IllegalArgumentException("Bạn không có quyền xem đơn hàng này.");
        }
        model.addAttribute("order", order);
        model.addAttribute("items", orderItems.findWithSeatsByOrderId(orderId));
        return "booking/order-detail";
    }

    @PostMapping("/orders/{orderId}/cancel")
    public String cancelOrder(@PathVariable Long orderId, Principal principal, RedirectAttributes redirectAttributes) {
        try {
            bookingService.cancelCustomerOrder(principal.getName(), orderId);
            redirectAttributes.addFlashAttribute("success", "Đã hủy đơn và giải phóng ghế.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/orders";
    }
}
