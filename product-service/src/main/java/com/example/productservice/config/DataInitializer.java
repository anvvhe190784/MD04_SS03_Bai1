package com.example.productservice.config;

import com.example.productservice.entity.Product;
import com.example.productservice.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final ProductRepository productRepository;

    @Override
    public void run(String... args) {
        if (productRepository.count() == 0) {
            log.info("Khởi tạo dữ liệu mẫu cho Product Service...");
            Product p1 = Product.builder()
                    .name("Laptop Dell XPS 15")
                    .price(new BigDecimal("1850.00"))
                    .stockQuantity(25)
                    .description("Laptop Dell XPS 15 Core i7 13th Gen, 32GB RAM, 1TB SSD")
                    .build();

            Product p2 = Product.builder()
                    .name("iPhone 16 Pro Max")
                    .price(new BigDecimal("1299.99"))
                    .stockQuantity(50)
                    .description("Apple iPhone 16 Pro Max 256GB Desert Titanium")
                    .build();

            Product p3 = Product.builder()
                    .name("Tai nghe Sony WH-1000XM5")
                    .price(new BigDecimal("349.00"))
                    .stockQuantity(100)
                    .description("Tai nghe chống ồn không dây cao cấp Sony WH-1000XM5")
                    .build();

            productRepository.saveAll(List.of(p1, p2, p3));
            log.info("Khởi tạo hoàn tất 3 sản phẩm mẫu.");
        }
    }
}
