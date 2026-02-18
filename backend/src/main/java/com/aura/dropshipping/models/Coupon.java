package com.aura.dropshipping.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "coupons")
public class Coupon {
    
    @Id
    private String id;
    
    @Indexed(unique = true)
    private String code;
    
    private String name;
    private String description;
    
    private DiscountType discountType;
    private BigDecimal discountValue;
    
    private BigDecimal minimumOrderAmount;
    private BigDecimal maximumDiscountAmount;
    
    private LocalDateTime validFrom;
    private LocalDateTime validTo;
    
    private Integer usageLimit;
    private int usageCount;
    
    private List<String> applicableCategories;
    private List<String> applicableProducts;
    
    private boolean active;
    private boolean stackable;
    
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    public enum DiscountType {
        PERCENTAGE,
        FIXED_AMOUNT,
        FREE_SHIPPING,
        BUY_X_GET_Y
    }
}