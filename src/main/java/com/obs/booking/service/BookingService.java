package com.obs.booking.service;

import com.obs.booking.entity.OrderItem;
import com.obs.booking.entity.OrderStatus;
import com.obs.booking.entity.PaymentMethod;
import com.obs.booking.entity.Seat;
import com.obs.booking.entity.SeatStatus;
import com.obs.booking.entity.Showtime;
import com.obs.booking.entity.TicketOrder;
import com.obs.booking.entity.UserAccount;
import com.obs.booking.repository.OrderItemRepository;
import com.obs.booking.repository.SeatRepository;
import com.obs.booking.repository.ShowtimeRepository;
import com.obs.booking.repository.TicketOrderRepository;
import com.obs.booking.repository.UserAccountRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class BookingService {
    private final ShowtimeRepository showtimes;
    private final SeatRepository seats;
    private final TicketOrderRepository orders;
    private final OrderItemRepository orderItems;
    private final UserAccountRepository users;

    public BookingService(ShowtimeRepository showtimes, SeatRepository seats, TicketOrderRepository orders,
                          OrderItemRepository orderItems, UserAccountRepository users) {
        this.showtimes = showtimes;
        this.seats = seats;
        this.orders = orders;
        this.orderItems = orderItems;
        this.users = users;
    }

    public List<Showtime> activeShowtimes() {
        return showtimes.findActiveWithProgram();
    }

    public List<Seat> seatsForShowtime(Long showtimeId) {
        return seats.findByShowtimeIdOrderByRowLabelAscSeatNumberAsc(showtimeId);
    }

    public BigDecimal priceFor(Showtime showtime, Seat seat) {
        BigDecimal discounted = BigDecimal.valueOf(100 - showtime.getDiscountPercent())
                .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
        return showtime.getBasePrice()
                .multiply(seat.getPriceMultiplier())
                .multiply(discounted)
                .setScale(0, RoundingMode.HALF_UP);
    }

    @Transactional
    public TicketOrder createOrder(String username, BookingRequest request) {
        Showtime showtime = showtimes.findById(request.getShowtimeId()).orElseThrow();
        UserAccount customer = users.findByUsername(username).orElseThrow();
        List<Seat> lockedSeats = seats.lockAllById(request.getSeatIds());
        if (lockedSeats.size() != request.getSeatIds().size()) {
            throw new IllegalArgumentException("Một số ghế không tồn tại.");
        }
        for (Seat seat : lockedSeats) {
            if (!seat.getShowtime().getId().equals(showtime.getId())) {
                throw new IllegalArgumentException("Ghế đã chọn không thuộc suất diễn này.");
            }
            if (seat.getStatus() != SeatStatus.AVAILABLE) {
                throw new IllegalArgumentException("Ghế " + seat.getDisplayName() + " không còn trống.");
            }
        }
        if (request.getPaymentMethod() == PaymentMethod.CASH && !StringUtils.hasText(request.getDeliveryAddress())) {
            throw new IllegalArgumentException("Vui lòng nhập địa chỉ giao vé giấy.");
        }

        BigDecimal total = lockedSeats.stream()
                .map(seat -> priceFor(showtime, seat))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        TicketOrder order = new TicketOrder();
        order.setCustomer(customer);
        order.setShowtime(showtime);
        order.setPaymentMethod(request.getPaymentMethod());
        order.setDeliveryAddress(request.getDeliveryAddress());
        order.setTotalAmount(total);
        order.setCreatedAt(LocalDateTime.now());
        order.setStatus(request.getPaymentMethod() == PaymentMethod.CREDIT_CARD
                ? OrderStatus.PAID
                : OrderStatus.WAITING_ASSIGNMENT);
        if (request.getPaymentMethod() == PaymentMethod.CREDIT_CARD) {
            order.setPaidAt(LocalDateTime.now());
        }
        TicketOrder saved = orders.save(order);

        for (Seat seat : lockedSeats) {
            seat.setStatus(SeatStatus.SOLD);
            OrderItem item = new OrderItem();
            item.setTicketOrder(saved);
            item.setSeat(seat);
            item.setUnitPrice(priceFor(showtime, seat));
            orderItems.save(item);
        }
        return saved;
    }

    @Transactional
    public void cancelCustomerOrder(String username, Long orderId) {
        TicketOrder order = orders.findById(orderId).orElseThrow();
        if (!order.getCustomer().getUsername().equals(username)) {
            throw new IllegalArgumentException("Bạn không có quyền hủy đơn hàng này.");
        }
        if (order.getStatus() != OrderStatus.WAITING_ASSIGNMENT && order.getStatus() != OrderStatus.DELIVERING) {
            throw new IllegalArgumentException("Chỉ có thể hủy đơn vé giấy chưa hoàn tất.");
        }
        cancelOrder(order);
    }

    @Transactional
    public void markDelivered(String username, Long orderId) {
        TicketOrder order = orders.findById(orderId).orElseThrow();
        if (order.getDeliveryStaff() == null || !order.getDeliveryStaff().getUsername().equals(username)) {
            throw new IllegalArgumentException("Đơn hàng không thuộc phân công của bạn.");
        }
        if (order.getStatus() != OrderStatus.DELIVERING) {
            throw new IllegalArgumentException("Chỉ cập nhật được đơn đang giao.");
        }
        order.setStatus(OrderStatus.DELIVERED);
        order.setDeliveredAt(LocalDateTime.now());
        order.setPaidAt(LocalDateTime.now());
    }

    @Transactional
    public void cancelDelivery(String username, Long orderId) {
        TicketOrder order = orders.findById(orderId).orElseThrow();
        if (order.getDeliveryStaff() == null || !order.getDeliveryStaff().getUsername().equals(username)) {
            throw new IllegalArgumentException("Đơn hàng không thuộc phân công của bạn.");
        }
        if (order.getStatus() != OrderStatus.DELIVERING) {
            throw new IllegalArgumentException("Chỉ hủy được đơn đang giao.");
        }
        cancelOrder(order);
    }

    private void cancelOrder(TicketOrder order) {
        order.setStatus(OrderStatus.CANCELLED);
        List<OrderItem> items = orderItems.findWithSeatsByOrderId(order.getId());
        for (OrderItem item : items) {
            item.getSeat().setStatus(SeatStatus.AVAILABLE);
        }
    }
}
