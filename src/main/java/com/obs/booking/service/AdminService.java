package com.obs.booking.service;

import com.obs.booking.entity.OrderStatus;
import com.obs.booking.entity.PaymentMethod;
import com.obs.booking.entity.Program;
import com.obs.booking.entity.Role;
import com.obs.booking.entity.Seat;
import com.obs.booking.entity.SeatStatus;
import com.obs.booking.entity.SeatTier;
import com.obs.booking.entity.Showtime;
import com.obs.booking.entity.TicketOrder;
import com.obs.booking.entity.UserAccount;
import com.obs.booking.repository.ProgramRepository;
import com.obs.booking.repository.SeatRepository;
import com.obs.booking.repository.ShowtimeRepository;
import com.obs.booking.repository.TicketOrderRepository;
import com.obs.booking.repository.UserAccountRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminService {
    private final ProgramRepository programs;
    private final ShowtimeRepository showtimes;
    private final SeatRepository seats;
    private final TicketOrderRepository orders;
    private final UserAccountRepository users;

    public AdminService(ProgramRepository programs, ShowtimeRepository showtimes, SeatRepository seats,
                        TicketOrderRepository orders, UserAccountRepository users) {
        this.programs = programs;
        this.showtimes = showtimes;
        this.seats = seats;
        this.orders = orders;
        this.users = users;
    }

    public List<TicketOrder> cashOrders() {
        return orders.findCashOrders(PaymentMethod.CASH);
    }

    @Transactional
    public TicketOrder assignDelivery(Long orderId, Long staffId) {
        TicketOrder order = orders.findById(orderId).orElseThrow();
        UserAccount staff = users.findById(staffId).orElseThrow();
        if (staff.getRole() != Role.DELIVERY_STAFF) {
            throw new IllegalArgumentException("Tài khoản được chọn không phải nhân viên giao vé.");
        }
        if (order.getStatus() != OrderStatus.WAITING_ASSIGNMENT) {
            throw new IllegalArgumentException("Chỉ phân công được đơn chờ phân công.");
        }
        order.setDeliveryStaff(staff);
        order.setStatus(OrderStatus.DELIVERING);
        return order;
    }

    @Transactional
    public void confirmFund(Long orderId) {
        TicketOrder order = orders.findById(orderId).orElseThrow();
        if (order.getStatus() != OrderStatus.DELIVERED) {
            throw new IllegalArgumentException("Chỉ xác nhận nộp quỹ cho đơn đã giao.");
        }
        order.setStatus(OrderStatus.FUND_CONFIRMED);
        order.setFundConfirmedAt(LocalDateTime.now());
    }

    @Transactional
    public Showtime createProgramAndShowtime(String title, String venue, String description, LocalDateTime startsAt,
                                             BigDecimal basePrice, int discountPercent) {
        Program program = new Program();
        program.setTitle(title);
        program.setVenue(venue);
        program.setDescription(description);
        program.setPosterUrl("");
        Program savedProgram = programs.save(program);

        Showtime showtime = new Showtime();
        showtime.setProgram(savedProgram);
        showtime.setStartsAt(startsAt);
        showtime.setBasePrice(basePrice);
        showtime.setDiscountPercent(discountPercent);
        Showtime savedShowtime = showtimes.save(showtime);
        createSeats(savedShowtime);
        return savedShowtime;
    }

    public ReportSummary report(LocalDate from, LocalDate to) {
        LocalDateTime start = from.atStartOfDay();
        LocalDateTime end = to.atTime(LocalTime.MAX);
        List<OrderStatus> revenueStatuses = List.of(OrderStatus.PAID, OrderStatus.DELIVERED, OrderStatus.FUND_CONFIRMED);
        BigDecimal revenue = orders.sumRevenue(revenueStatuses, start, end);
        long totalOrders = orders.countByCreatedAtBetween(start, end);
        long successfulOrders = orders.countByStatusInAndCreatedAtBetween(revenueStatuses, start, end);
        List<ShowtimeSalesReport> showtimeReports = showtimes.findWithProgramByStartsAtBetween(start, end).stream()
                .map(showtime -> {
                    long totalSeats = seats.countByShowtimeId(showtime.getId());
                    long soldSeats = seats.countByShowtimeIdAndStatus(showtime.getId(), SeatStatus.SOLD);
                    BigDecimal showtimeRevenue = orders.sumRevenueByShowtime(showtime.getId(), revenueStatuses, start, end);
                    double soldPercent = totalSeats == 0 ? 0 : (soldSeats * 100.0) / totalSeats;
                    return new ShowtimeSalesReport(showtime, totalSeats, soldSeats, soldPercent, showtimeRevenue);
                })
                .toList();
        return new ReportSummary(from, to, revenue, totalOrders, successfulOrders, showtimeReports);
    }

    private void createSeats(Showtime showtime) {
        for (char row = 'A'; row <= 'J'; row++) {
            for (int number = 1; number <= 20; number++) {
                Seat seat = new Seat();
                seat.setShowtime(showtime);
                seat.setRowLabel(String.valueOf(row));
                seat.setSeatNumber(number);
                if (row <= 'B') {
                    seat.setTier(SeatTier.VIP);
                    seat.setPriceMultiplier(BigDecimal.valueOf(1.6));
                } else if (row >= 'I') {
                    seat.setTier(SeatTier.BALCONY);
                    seat.setPriceMultiplier(BigDecimal.valueOf(0.8));
                } else {
                    seat.setTier(SeatTier.STANDARD);
                    seat.setPriceMultiplier(BigDecimal.ONE);
                }
                seat.setStatus(SeatStatus.AVAILABLE);
                seats.save(seat);
            }
        }
    }

    public record ReportSummary(LocalDate from, LocalDate to, BigDecimal revenue, long totalOrders, long successfulOrders,
                                List<ShowtimeSalesReport> showtimeReports) {
    }

    public record ShowtimeSalesReport(Showtime showtime, long totalSeats, long soldSeats, double soldPercent,
                                      BigDecimal revenue) {
    }
}
