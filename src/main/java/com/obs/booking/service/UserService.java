package com.obs.booking.service;

import com.obs.booking.entity.Role;
import com.obs.booking.entity.UserAccount;
import com.obs.booking.repository.UserAccountRepository;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {
    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserAccountRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserAccount registerCustomer(RegistrationForm form) {
        if (!form.getPassword().equals(form.getConfirmPassword())) {
            throw new IllegalArgumentException("Mật khẩu xác nhận không khớp.");
        }
        if (users.existsByUsername(form.getUsername())) {
            throw new IllegalArgumentException("Tên đăng nhập đã tồn tại.");
        }
        if (users.existsByEmail(form.getEmail())) {
            throw new IllegalArgumentException("Email đã tồn tại.");
        }
        UserAccount user = new UserAccount();
        user.setUsername(form.getUsername().trim());
        user.setEmail(form.getEmail().trim());
        user.setFullName(form.getFullName().trim());
        user.setPhone(form.getPhone());
        user.setPasswordHash(passwordEncoder.encode(form.getPassword()));
        user.setRole(Role.CUSTOMER);
        return users.save(user);
    }

    @Transactional
    public void changePassword(String username, String newPassword, String confirmPassword) {
        if (!newPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException("Mật khẩu xác nhận không khớp.");
        }
        if (!newPassword.matches("^(?=.*[A-Za-z])(?=.*\\d).{8,}$")) {
            throw new IllegalArgumentException("Mật khẩu cần tối thiểu 8 ký tự, có chữ và số.");
        }
        UserAccount user = users.findByUsername(username).orElseThrow();
        user.setPasswordHash(passwordEncoder.encode(newPassword));
    }

    public List<UserAccount> deliveryStaff() {
        return users.findByRole(Role.DELIVERY_STAFF);
    }
}
