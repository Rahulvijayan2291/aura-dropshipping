package com.aura.dropshipping.utils;

import com.aura.dropshipping.models.Product;
import com.aura.dropshipping.models.User;
import com.aura.dropshipping.repositories.ProductRepository;
import com.aura.dropshipping.repositories.UserRepository;
import com.github.javafaker.Faker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class SeedDataLoader implements CommandLineRunner {
    
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final PasswordEncoder passwordEncoder;
    private final Faker faker = new Faker(new Locale("en"));
    
    @Override
    public void run(String... args) throws Exception {
        loadUsers();
        loadProducts();
        log.info("Seed data loaded successfully");
    }
    
    private void loadUsers() {
        if (userRepository.count() == 0) {
            log.info("Loading seed users...");
            
            // Admin user
            User admin = User.builder()
                .email("admin@auradropshipping.com")
                .password(passwordEncoder.encode("Admin@123"))
                .firstName("System")
                .lastName("Administrator")
                .roles(Arrays.asList("ROLE_ADMIN", "ROLE_USER"))
                .status(User.AccountStatus.ACTIVE)
                .emailVerified(true)
                .active(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
            
            userRepository.save(admin);
            
            // Regular users
            for (int i = 0; i < 10; i++) {
                User user = User.builder()
                    .email(faker.internet().emailAddress())
                    .password(passwordEncoder.encode("User@123"))
                    .firstName(faker.name().firstName())
                    .lastName(faker.name().lastName())
                    .phone(faker.phoneNumber().phoneNumber())
                    .roles(Arrays.asList("ROLE_USER"))
                    .status(User.AccountStatus.ACTIVE)
                    .emailVerified(true)
                    .active(true)
                    .createdAt(LocalDateTime.now().minusDays(faker.number().numberBetween(1, 365)))
                    .updatedAt(LocalDateTime.now())
                    .build();
                
                userRepository.save(user);
            }
            
            log.info("{} users created", userRepository.count());
        }
    }
    
    private void loadProducts() {
        if (productRepository.count() == 0) {
            log.info("Loading seed products...");
            
            List<String> categories = Arrays.asList(
                "Electronics", "Clothing", "Books", "Home & Garden", 
                "Sports", "Toys", "Beauty", "Automotive"
            );
            
            List<String> suppliers = Arrays.asList(
                "AliExpress", "CJDropshipping", "Spocket", "SaleHoo",
                "Modalyst", "Printful", "Doba"
            );
            
            for (int i = 0; i < 100; i++) {
                String category = categories.get(faker.number().numberBetween(0, categories.size()));
                String supplier = suppliers.get(faker.number().numberBetween(0, suppliers.size()));
                
                BigDecimal costPrice = BigDecimal.valueOf(faker.number().randomDouble(2, 10, 500));
                BigDecimal sellingPrice = costPrice.multiply(new BigDecimal("1.3"));
                
                Product product = Product.builder()
                    .sku("SKU-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                    .slug(faker.internet().slug())
                    .name(faker.commerce().productName())
                    .description(faker.lorem().paragraph())
                    .shortDescription(faker.lorem().sentence())
                    .costPrice(costPrice)
                    .sellingPrice(sellingPrice)
                    .compareAtPrice(sellingPrice.multiply(new BigDecimal("1.2")))
                    .profit(sellingPrice.subtract(costPrice))
                    .profitMargin(new BigDecimal("30"))
                    .quantity(faker.number().numberBetween(10, 1000))
                    .reservedQuantity(0)
                    .lowStockThreshold(10)
                    .categoryName(category)
                    .tags(Arrays.asList(
                        faker.commerce().color(),
                        faker.commerce().material()
                    ))
                    .images(Arrays.asList(
                        faker.internet().image(),
                        faker.internet().image()
                    ))
                    .supplierName(supplier)
                    .supplierSku(faker.commerce().promotionCode())
                    .estimatedDeliveryDays(faker.number().numberBetween(3, 15))
                    .shippingCost(BigDecimal.valueOf(faker.number().randomDouble(2, 5, 30)))
                    .freeShipping(faker.bool().bool())
                    .active(true)
                    .featured(faker.bool().bool())
                    .published(true)
                    .publishedAt(LocalDateTime.now())
                    .averageRating(faker.number().randomDouble(1, 3, 5))
                    .reviewCount(faker.number().numberBetween(0, 100))
                    .soldCount(faker.number().numberBetween(0, 500))
                    .viewCount(faker.number().numberBetween(0, 5000))
                    .createdAt(LocalDateTime.now().minusDays(faker.number().numberBetween(1, 180)))
                    .updatedAt(LocalDateTime.now())
                    .build();
                
                product.calculateAvailableQuantity();
                productRepository.save(product);
            }
            
            log.info("{} products created", productRepository.count());
        }
    }
}