package com.aura.dropshipping.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductResponse {
    private String id;
    private String sku;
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
    private Integer availableQuantity;
    private Integer lowStockThreshold;
    private String categoryId;
    private String categoryName;
    private List<String> tags;
    private List<String> images;
    private Map<String, String> attributes;
    private Map<String, String> specifications;
    private String supplierId;
    private String supplierName;
    private Integer estimatedDeliveryDays;
    private BigDecimal shippingCost;
    private boolean freeShipping;
    private boolean active;
    private boolean featured;
    private double averageRating;
    private int reviewCount;
    private int soldCount;
    private int viewCount;
    private String metaTitle;
    private String metaDescription;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}