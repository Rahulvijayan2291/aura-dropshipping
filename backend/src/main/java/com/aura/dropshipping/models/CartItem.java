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
public class CartItem {
    
    private String id;
    private String productId;
    private String name;
    private String sku;
    private String slug;
    private String image;
    private BigDecimal unitPrice;
    private BigDecimal compareAtPrice;
    private int quantity;
    private BigDecimal totalPrice;
    private String supplierId;
    private String supplierName;
    private String supplierSku;
    private Map<String, String> selectedOptions;
    private Map<String, Object> metadata;
    private LocalDateTime addedAt;
    
    public void calculateTotal() {
        if (unitPrice != null && quantity > 0) {
            this.totalPrice = unitPrice.multiply(BigDecimal.valueOf(quantity));
        } else {
            this.totalPrice = BigDecimal.ZERO;
        }
    }
}