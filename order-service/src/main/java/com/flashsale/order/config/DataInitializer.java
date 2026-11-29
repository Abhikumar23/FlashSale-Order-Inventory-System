package com.flashsale.order.config;

import com.flashsale.order.product.Product;
import com.flashsale.order.product.ProductRepository;
import com.flashsale.order.security.Role;
import com.flashsale.order.security.User;
import com.flashsale.order.security.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.admin-username}")
    private String adminUsername;

    @Value("${app.seed.admin-password}")
    private String adminPassword;

    @Override
    public void run(String... args) {
        if (!userRepository.existsByUsername(adminUsername)) {
            userRepository.save(User.builder()
                    .username(adminUsername)
                    .password(passwordEncoder.encode(adminPassword))
                    .role(Role.ADMIN)
                    .build());
            log.info("Created admin user '{}'", adminUsername);
        }

        if (productRepository.count() == 0) {
            Instant now = Instant.now();
            productRepository.save(product("iPhone 15 (128GB) - Flash Sale", "Limited drop: 100 units only",
                    "59999.00", 100, now.minus(Duration.ofMinutes(5)), now.plus(Duration.ofDays(7)), 1));
            productRepository.save(product("Samsung Galaxy S24", "Big discount for the next 7 days",
                    "64999.00", 200, now.minus(Duration.ofHours(1)), now.plus(Duration.ofDays(7)), 2));
            productRepository.save(product("Sony WH-1000XM5 Headphones", "Starts in two days",
                    "29999.00", 50, now.plus(Duration.ofDays(2)), now.plus(Duration.ofDays(3)), 2));
            productRepository.save(product("PlayStation 5 Slim", "This sale is already over",
                    "44999.00", 30, now.minus(Duration.ofDays(3)), now.minus(Duration.ofDays(1)), 1));
            log.info("Created demo products");
        }
    }

    private Product product(String name, String description, String price, int stock,
                            Instant start, Instant end, int maxPerUser) {
        return Product.builder()
                .name(name)
                .description(description)
                .price(new BigDecimal(price))
                .totalStock(stock)
                .availableStock(stock)
                .saleStart(start)
                .saleEnd(end)
                .maxPerUser(maxPerUser)
                .active(true)
                .build();
    }
}
