package com.aura.dropshipping.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "suppliers")
public class Supplier {
    
    @Id
    private String id;
    
    @Indexed(unique = true)
    private String supplierCode;
    
    private String name;
    private String description;
    private String logo;
    private String website;
    
    // API Integration
    private String apiEndpoint;
    private String apiKey;
    private String apiSecret;
    private ApiType apiType;
    private String apiVersion;
    
    // Contact Information
    private ContactInfo contactInfo;
    private Address address;
    
    // Status
    @Builder.Default
    private SupplierStatus status = SupplierStatus.PENDING;
    
    // Products
    private List<String> categories;
    private int totalProducts;
    private int activeProducts;
    
    // Shipping
    private Map<String, String> shippingMethods;
    private Map<String, BigDecimal> shippingRates;
    private Integer averageDeliveryDays;
    
    // Business Terms
    private Integer minOrderQuantity;
    private BigDecimal minOrderAmount;
    private BigDecimal commission;
    private String paymentTerms;
    private String returnPolicy;
    private String warrantyInfo;
    
    // Performance Metrics
    private double rating;
    private int totalOrders;
    private int successfulOrders;
    private int failedOrders;
    private int cancelledOrders;
    private double fulfillmentRate;
    private double averageResponseTime;
    
    // Sync Settings
    private boolean active;
    private boolean autoSync;
    private String syncFrequency;
    private LocalDateTime lastSyncAt;
    private LocalDateTime nextSyncAt;
    private String syncStatus;
    private String lastSyncError;
    
    // Metadata
    private Map<String, Object> metadata;
    private String notes;
    
    @CreatedDate
    private LocalDateTime createdAt;
    
    @LastModifiedDate
    private LocalDateTime updatedAt;
    
    private LocalDateTime approvedAt;
    private String approvedBy;
    
    public enum SupplierStatus {
        PENDING,
        APPROVED,
        REJECTED,
        SUSPENDED,
        INACTIVE,
        UNDER_REVIEW
    }
    
    public enum ApiType {
        REST,
        SOAP,
        GRAPHQL,
        CSV,
        XML,
        CUSTOM
    }
    
    public void calculateFulfillmentRate() {
        if (totalOrders > 0) {
            this.fulfillmentRate = (double) successfulOrders / totalOrders * 100;
        }
    }
}