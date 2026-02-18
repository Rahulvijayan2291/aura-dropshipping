package com.aura.dropshipping.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "carts")
public class Cart {
    
    @Id
    private String id;
    
    @Indexed(unique = true)
    private String userId;
    
    @Builder.Default
    private String sessionId = generateSessionId();
    
    @Builder.Default
    private List<CartItem> items = new ArrayList<>();
    
    private BigDecimal subtotal;
    private BigDecimal discountAmount;
    private String discountCode;
    private BigDecimal taxAmount;
    private BigDecimal shippingAmount;
    private BigDecimal total;
    
    @Builder.Default
    private int itemCount = 0;
    
    private String couponId;
    private String couponCode;
    private BigDecimal couponDiscount;
    
    private String currency;
    private BigDecimal exchangeRate;
    
    private Map<String, String> metadata;
    
    @CreatedDate
    private LocalDateTime createdAt;
    
    @LastModifiedDate
    private LocalDateTime updatedAt;
    
    @Builder.Default
    private LocalDateTime expiresAt = LocalDateTime.now().plusDays(7);
    
    private boolean isActive;
    private boolean isConvertedToOrder;
    private String convertedOrderId;
    
    private static String generateSessionId() {
        return "SESSION-" + UUID.randomUUID().toString();
    }
    
    public void calculateTotals() {
        this.subtotal = items.stream()
            .map(item -> item.getTotalPrice() != null ? item.getTotalPrice() : BigDecimal.ZERO)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        this.total = this.subtotal
            .add(this.taxAmount != null ? this.taxAmount : BigDecimal.ZERO)
            .add(this.shippingAmount != null ? this.shippingAmount : BigDecimal.ZERO)
            .subtract(this.discountAmount != null ? this.discountAmount : BigDecimal.ZERO)
            .subtract(this.couponDiscount != null ? this.couponDiscount : BigDecimal.ZERO);
        
        // Ensure total is not negative
        if (this.total.compareTo(BigDecimal.ZERO) < 0) {
            this.total = BigDecimal.ZERO;
        }

        this.itemCount = items.stream()
            .mapToInt(CartItem::getQuantity)
            .sum();
    }
    
    public void addItem(CartItem item) {
        // Check if item already exists
        for (CartItem existingItem : items) {
            if (existingItem.getProductId().equals(item.getProductId()) &&
                areOptionsEqual(existingItem.getSelectedOptions(), item.getSelectedOptions())) {
                
                existingItem.setQuantity(existingItem.getQuantity() + item.getQuantity());
                existingItem.calculateTotal();
                calculateTotals();
                return;
            }
        }
        
        // Add new item
        item.calculateTotal();
        items.add(item);
        calculateTotals();
    }
    
    public void removeItem(String productId) {
        items.removeIf(item -> item.getProductId().equals(productId));
        calculateTotals();
    }
    
    public void removeItem(String productId, Map<String, String> options) {
        items.removeIf(item -> 
            item.getProductId().equals(productId) && 
            areOptionsEqual(item.getSelectedOptions(), options)
        );
        calculateTotals();
    }
    
    public void updateItemQuantity(String productId, int quantity) {
        updateItemQuantity(productId, null, quantity);
    }
    
    public void updateItemQuantity(String productId, Map<String, String> options, int quantity) {
        items.stream()
            .filter(item -> item.getProductId().equals(productId) && 
                areOptionsEqual(item.getSelectedOptions(), options))
            .findFirst()
            .ifPresent(item -> {
                item.setQuantity(quantity);
                item.calculateTotal();
            });
        calculateTotals();
    }
    
    public void clear() {
        this.items.clear();
        this.subtotal = BigDecimal.ZERO;
        this.total = BigDecimal.ZERO;
        this.itemCount = 0;
        this.discountCode = null;
        this.discountAmount = null;
        this.couponCode = null;
        this.couponDiscount = null;
        this.updatedAt = LocalDateTime.now();
    }
    
    public boolean isEmpty() {
        return items.isEmpty();
    }
    
    private boolean areOptionsEqual(Map<String, String> opts1, Map<String, String> opts2) {
        if (opts1 == null && opts2 == null) return true;
        if (opts1 == null || opts2 == null) return false;
        if (opts1.size() != opts2.size()) return false;
        
        // Check if all entries in opts1 exist and match in opts2
        for (Map.Entry<String, String> entry : opts1.entrySet()) {
            if (!opts2.containsKey(entry.getKey()) || !opts2.get(entry.getKey()).equals(entry.getValue())) {
                return false;
            }
        }
        return true;
    }
}