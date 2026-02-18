package com.aura.dropshipping.dto.response;

import com.aura.dropshipping.models.Supplier;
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
public class SupplierResponse {
    
    private String id;
    private String supplierCode;
    private String name;
    private String description;
    private String logo;
    private String website;
    
    private String apiEndpoint;
    private Supplier.ApiType apiType;
    
    private Map<String, String> contactInfo;
    private Map<String, String> address;
    
    private Supplier.SupplierStatus status;
    
    private List<String> categories;
    private int totalProducts;
    private int activeProducts;
    
    private Map<String, String> shippingMethods;
    private Map<String, BigDecimal> shippingRates;
    private Integer averageDeliveryDays;
    
    private Integer minOrderQuantity;
    private BigDecimal minOrderAmount;
    private BigDecimal commission;
    
    private String paymentTerms;
    private String returnPolicy;
    private String warrantyInfo;
    
    private double rating;
    private int totalOrders;
    private double fulfillmentRate;
    
    private boolean active;
    private boolean autoSync;
    private LocalDateTime lastSyncAt;
    private String syncStatus;
    
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}