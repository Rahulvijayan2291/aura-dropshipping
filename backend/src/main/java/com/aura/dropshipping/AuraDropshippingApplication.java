package com.aura.dropshipping;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.data.mongodb.config.EnableMongoAuditing;
// import org.springframework.data.mongodb.repository.config.EnableMongoRepositories; // <-- REMOVE THIS LINE
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableMongoAuditing
@EnableCaching
@EnableAsync
@EnableScheduling
// @EnableMongoRepositories(basePackages = "com.aura.dropshipping.repositories") // <-- REMOVE THIS LINE
@EnableConfigurationProperties
@OpenAPIDefinition(
    info = @Info(
        title = "Aura Dropshipping API",
        version = "2.0.0",
        description = "High-conversion dropshipping platform API",
        contact = @Contact(
            name = "Aura Support",
            email = "support@auradropshipping.com",
            url = "https://auradropshipping.com"
        ),
        license = @License(
            name = "Proprietary",
            url = "https://auradropshipping.com/license"
        )
    )
)
public class AuraDropshippingApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(AuraDropshippingApplication.class, args);
    }
}