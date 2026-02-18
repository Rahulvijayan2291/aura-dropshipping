package com.aura.dropshipping.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderItem {
    private String id;
    private String productId;
    private String name;
    private String sku;
    private String slug;
    private String image;
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal compareAtPrice;
    private BigDecimal totalPrice;
    private String supplierId;
    private String supplierName;
    private String supplierSku;
    private BigDecimal supplierPrice;
    private BigDecimal profit;
    private Double profitMargin;
    private Map<String, String> selectedOptions;
    private Map<String, Object> metadata;
    private LocalDateTime addedAt;
    
    public void calculateTotal() {
        if (unitPrice != null && quantity != null) {
            this.totalPrice = unitPrice.multiply(BigDecimal.valueOf(quantity));
            
            if (supplierPrice != null) {
                this.profit = totalPrice.subtract(supplierPrice.multiply(BigDecimal.valueOf(quantity)));
                this.profitMargin = profit.divide(totalPrice, 4, BigDecimal.ROUND_HALF_UP).doubleValue() * 100;
            }
        }
    }
}