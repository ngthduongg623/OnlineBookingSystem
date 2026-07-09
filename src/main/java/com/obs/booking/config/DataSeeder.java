package com.obs.booking.config;

import com.obs.booking.entity.Program;
import com.obs.booking.entity.Role;
import com.obs.booking.entity.Seat;
import com.obs.booking.entity.SeatStatus;
import com.obs.booking.entity.SeatTier;
import com.obs.booking.entity.Showtime;
import com.obs.booking.entity.UserAccount;
import com.obs.booking.repository.ProgramRepository;
import com.obs.booking.repository.SeatRepository;
import com.obs.booking.repository.ShowtimeRepository;
import com.obs.booking.repository.UserAccountRepository;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataSeeder {
    @Bean
    CommandLineRunner seedData(UserAccountRepository users, ProgramRepository programs, ShowtimeRepository showtimes,
                               SeatRepository seats, PasswordEncoder encoder) {
        return args -> {
            seedUser(users, encoder, "admin", "admin@obs.local", "Quản lý hệ thống", Role.ADMIN);
            seedUser(users, encoder, "shipper", "shipper@obs.local", "Nhân viên giao vé", Role.DELIVERY_STAFF);
            seedUser(users, encoder, "customer", "customer@obs.local", "Khách hàng mẫu", Role.CUSTOMER);

            if (programs.count() > 0) {
                return;
            }

            Program program = new Program();
            program.setTitle("Đêm Nhạc Sắc Màu");
            program.setVenue("Nhà hát Trung tâm");
            program.setDescription("Chương trình biểu diễn nghệ thuật kết hợp âm nhạc, ánh sáng và sân khấu đương đại.");
            program.setPosterUrl("https://images.unsplash.com/photo-1501281668745-f7f57925c3b4?auto=format&fit=crop&w=1200&q=80");
            Program savedProgram = programs.save(program);

            LocalDate nextWednesday = LocalDate.now();
            while (nextWednesday.getDayOfWeek() != DayOfWeek.WEDNESDAY) {
                nextWednesday = nextWednesday.plusDays(1);
            }
            createShowtime(showtimes, seats, savedProgram, nextWednesday.atTime(LocalTime.of(20, 0)), BigDecimal.valueOf(350000), 30);
            createShowtime(showtimes, seats, savedProgram, LocalDateTime.now().plusDays(5).withHour(19).withMinute(30), BigDecimal.valueOf(350000), 0);
        };
    }

    private void seedUser(UserAccountRepository users, PasswordEncoder encoder, String username, String email,
                          String fullName, Role role) {
        if (users.existsByUsername(username)) {
            return;
        }
        UserAccount user = new UserAccount();
        user.setUsername(username);
        user.setEmail(email);
        user.setFullName(fullName);
        user.setPhone("0900000000");
        user.setPasswordHash(encoder.encode("Password1"));
        user.setRole(role);
        users.save(user);
    }

    private void createShowtime(ShowtimeRepository showtimes, SeatRepository seats, Program program,
                                LocalDateTime startsAt, BigDecimal basePrice, int discountPercent) {
        Showtime showtime = new Showtime();
        showtime.setProgram(program);
        showtime.setStartsAt(startsAt);
        showtime.setBasePrice(basePrice);
        showtime.setDiscountPercent(discountPercent);
        Showtime savedShowtime = showtimes.save(showtime);
        for (char row = 'A'; row <= 'J'; row++) {
            for (int number = 1; number <= 20; number++) {
                Seat seat = new Seat();
                seat.setShowtime(savedShowtime);
                seat.setRowLabel(String.valueOf(row));
                seat.setSeatNumber(number);
                seat.setStatus(SeatStatus.AVAILABLE);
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
                seats.save(seat);
            }
        }
    }
}
