package com.aura.dropshipping.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
public class ProductRequest {
    
    @NotBlank(message = "SKU is required")
    private String sku;
    
    @NotBlank(message = "Product name is required")
    private String name;
    
    private String description;
    private String shortDescription;
    
    @NotNull(message = "Cost price is required")
    @Positive(message = "Cost price must be positive")
    private BigDecimal costPrice;
    
    private BigDecimal compareAtPrice;
    
    @NotNull(message = "Quantity is required")
    @Min(value = 0, message = "Quantity cannot be negative")
    private Integer quantity;
    
    private Integer lowStockThreshold;
    
    @NotBlank(message = "Category is required")
    private String categoryId;
    
    private String categoryName;
    
    private List<String> tags;
    private List<String> images;
    private Map<String, String> attributes;
    private Map<String, String> specifications;
    
    private String supplierId;
    private String supplierName;
    private String supplierSku;
    
    private Integer estimatedDeliveryDays;
    private String shippingMethod;
    private BigDecimal shippingCost;
    private boolean freeShipping;
    
    private boolean active;
    private boolean featured;
    
    private String metaTitle;
    private String metaDescription;
    private String metaKeywords;
}