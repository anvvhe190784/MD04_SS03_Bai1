package com.example.orderservice.config;

import com.example.orderservice.entity.Order;
import com.example.orderservice.entity.OrderStatus;
import com.example.orderservice.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final OrderRepository orderRepository;

    @Override
    public void run(String... args) {
        if (orderRepository.count() == 0) {
            log.info("Khởi tạo dữ liệu mẫu cho Order Service...");
            Order o1 = Order.builder()
                    .customerId(1L)
                    .orderDate(LocalDateTime.now().minusDays(2))
                    .totalAmount(new BigDecimal("1850.00"))
                    .status(OrderStatus.DELIVERED)
                    .build();

            Order o2 = Order.builder()
                    .customerId(2L)
                    .orderDate(LocalDateTime.now().minusHours(5))
                    .totalAmount(new BigDecimal("1299.99"))
                    .status(OrderStatus.SHIPPED)
                    .build();

            Order o3 = Order.builder()
                    .customerId(1L)
                    .orderDate(LocalDateTime.now().minusMinutes(30))
                    .totalAmount(new BigDecimal("349.00"))
                    .status(OrderStatus.PENDING)
                    .build();

            orderRepository.saveAll(List.of(o1, o2, o3));
            log.info("Khởi tạo hoàn tất 3 đơn hàng mẫu.");
        }
    }
}
