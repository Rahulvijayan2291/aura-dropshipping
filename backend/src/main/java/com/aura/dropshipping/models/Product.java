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
@Document(collection = "products")
public class Product {
    
    @Id
    private String id;
    
    @Indexed(unique = true)
    private String sku;
    
    @Indexed(unique = true)
    private String slug;
    
    private String name;
    private String description;
    private String shortDescription;
    
    private BigDecimal costPrice;
    private BigDecimal sellingPrice;
    private BigDecimal compareAtPrice;
    private BigDecimal profit;
    private BigDecimal profitMargin;
    
    private Integer quantity;
    private Integer reservedQuantity;
    private Integer availableQuantity;
    private Integer lowStockThreshold;
    
    @Indexed
    private String categoryId;
    private String categoryName;
    
    private List<String> tags;
    private List<String> images;
    private Map<String, String> attributes;
    private Map<String, String> specifications;
    
    private String supplierId;
    private String supplierName;
    private String supplierSku;
    private String supplierProductUrl;
    
    private Integer estimatedDeliveryDays;
    private String shippingMethod;
    private BigDecimal shippingCost;
    private boolean freeShipping;
    
    private boolean active;
    private boolean featured;
    private boolean published;
    private LocalDateTime publishedAt;
    
    private double averageRating;
    private int reviewCount;
    private int soldCount;
    private int viewCount;
    
    private String metaTitle;
    private String metaDescription;
    private String metaKeywords;
    
    @CreatedDate
    private LocalDateTime createdAt;
    
    @LastModifiedDate
    private LocalDateTime updatedAt;
    
    private LocalDateTime lastSyncedAt;
    private LocalDateTime deletedAt;
    
    // Business methods
    public void calculateAvailableQuantity() {
        this.availableQuantity = this.quantity - this.reservedQuantity;
    }
    
    public void calculateProfit() {
        if (this.costPrice != null && this.sellingPrice != null) {
            this.profit = this.sellingPrice.subtract(this.costPrice);
            this.profitMargin = this.profit
                .divide(this.costPrice, 4, BigDecimal.ROUND_HALF_UP)
                .multiply(new BigDecimal("100"));
        }
    }
    
    public boolean isLowStock() {
        return this.availableQuantity <= this.lowStockThreshold;
    }
    
    public boolean isOutOfStock() {
        return this.availableQuantity <= 0;
    }
}