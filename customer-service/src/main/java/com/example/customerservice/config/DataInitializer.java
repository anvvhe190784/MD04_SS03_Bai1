package com.example.customerservice.config;

import com.example.customerservice.entity.Customer;
import com.example.customerservice.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (customerRepository.count() == 0) {
            log.info("Khởi tạo dữ liệu mẫu cho Customer Service...");
            Customer c1 = Customer.builder()
                    .fullName("Nguyen Van A")
                    .email("nguyenvana@example.com")
                    .password(passwordEncoder.encode("secret123"))
                    .build();

            Customer c2 = Customer.builder()
                    .fullName("Tran Thi B")
                    .email("tranthib@example.com")
                    .password(passwordEncoder.encode("secret456"))
                    .build();

            Customer c3 = Customer.builder()
                    .fullName("Le Van C")
                    .email("levanc@example.com")
                    .password(passwordEncoder.encode("secret789"))
                    .build();

            customerRepository.saveAll(List.of(c1, c2, c3));
            log.info("Khởi tạo hoàn tất 3 khách hàng mẫu (mật khẩu đã được mã hóa BCrypt).");
        }
    }
}
