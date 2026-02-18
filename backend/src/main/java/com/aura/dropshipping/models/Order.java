package com.aura.dropshipping.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "orders")
@CompoundIndex(def = "{'userId': 1, 'orderDate': -1}")
public class Order {
    
    @Id
    private String id;
    
    @Indexed(unique = true)
    @Builder.Default
    private String orderNumber = generateOrderNumber();
    
    @Indexed
    private String userId;
    
    private String userEmail;
    private String userName;
    private String userPhone;
    
    @Builder.Default
    private List<OrderItem> items = new ArrayList<>();
    
    private Address shippingAddress;
    private Address billingAddress;
    private boolean sameAsShipping;
    
    private BigDecimal subtotal;
    private BigDecimal discountAmount;
    private String discountCode;
    private BigDecimal taxAmount;
    private BigDecimal shippingAmount;
    private BigDecimal totalAmount;
    
    @Builder.Default
    private String currency = "USD";
    
    private BigDecimal exchangeRate;
    
    private String paymentMethod;
    private String paymentId;
    private String paymentIntentId;
    private String paymentClientSecret;
    
    @Builder.Default
    private PaymentStatus paymentStatus = PaymentStatus.PENDING;
    
    private LocalDateTime paidAt;
    
    @Builder.Default
    private OrderStatus orderStatus = OrderStatus.PENDING;
    
    private String trackingNumber;
    private String carrier;
    private String shippingMethod;
    private LocalDateTime shippedDate;
    private LocalDateTime estimatedDeliveryDate;
    private LocalDateTime deliveredDate;
    
    private String notes;
    private String adminNotes;
    
    @Builder.Default
    private boolean dropshippingOrder = true;
    
    @Builder.Default
    private List<String> supplierOrders = new ArrayList<>();
    
    private String ipAddress;
    private String userAgent;
    
    private boolean isGift;
    private String giftMessage;
    private String giftFrom;
    private String giftTo;
    
    private String cancellationReason;
    private LocalDateTime cancelledAt;
    private String cancelledBy;
    
    private String refundReason;
    private BigDecimal refundAmount;
    private LocalDateTime refundedAt;
    private String refundId;
    
    @Builder.Default
    private Map<String, Object> metadata = new HashMap<>();
    
    @CreatedDate
    private LocalDateTime orderDate;
    
    @LastModifiedDate
    private LocalDateTime updatedAt;
    
    public enum OrderStatus {
        PENDING("Pending"),
        PROCESSING("Processing"),
        CONFIRMED("Confirmed"),
        PACKING("Packing"),
        SHIPPED("Shipped"),
        IN_TRANSIT("In Transit"),
        OUT_FOR_DELIVERY("Out for Delivery"),
        DELIVERED("Delivered"),
        COMPLETED("Completed"),
        CANCELLED("Cancelled"),
        REFUNDED("Refunded"),
        PARTIALLY_REFUNDED("Partially Refunded"),
        ON_HOLD("On Hold"),
        FAILED("Failed"),
        AWAITING_PAYMENT("Awaiting Payment"),
        AWAITING_FULFILLMENT("Awaiting Fulfillment"),
        AWAITING_SHIPMENT("Awaiting Shipment"),
        AWAITING_PICKUP("Awaiting Pickup"),
        RETURNED("Returned"),
        EXCHANGED("Exchanged");
        
        private final String displayName;
        
        OrderStatus(String displayName) {
            this.displayName = displayName;
        }
        
        public String getDisplayName() {
            return displayName;
        }
    }
    
    public enum PaymentStatus {
        PENDING("Pending"),
        PROCESSING("Processing"),
        PAID("Paid"),
        FAILED("Failed"),
        REFUNDED("Refunded"),
        PARTIALLY_REFUNDED("Partially Refunded"),
        CANCELLED("Cancelled"),
        AWAITING_PAYMENT_METHOD("Awaiting Payment Method"),
        REQUIRES_ACTION("Requires Action"),
        REQUIRES_CAPTURE("Requires Capture");
        
        private final String displayName;
        
        PaymentStatus(String displayName) {
            this.displayName = displayName;
        }
        
        public String getDisplayName() {
            return displayName;
        }
    }
    
    public void calculateTotals() {
        this.subtotal = items.stream()
            .map(item -> item.getTotalPrice() != null ? item.getTotalPrice() : BigDecimal.ZERO)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        this.totalAmount = this.subtotal
            .add(this.taxAmount != null ? this.taxAmount : BigDecimal.ZERO)
            .add(this.shippingAmount != null ? this.shippingAmount : BigDecimal.ZERO)
            .subtract(this.discountAmount != null ? this.discountAmount : BigDecimal.ZERO);
        
        if (this.totalAmount.compareTo(BigDecimal.ZERO) < 0) {
            this.totalAmount = BigDecimal.ZERO;
        }
    }
    
    public void addItem(OrderItem item) {
        this.items.add(item);
        calculateTotals();
    }
    
    public void removeItem(String productId) {
        this.items.removeIf(item -> item.getProductId().equals(productId));
        calculateTotals();
    }
    
    public void updatePaymentStatus(PaymentStatus status, String paymentId) {
        this.paymentStatus = status;
        this.paymentId = paymentId;
        
        if (status == PaymentStatus.PAID) {
            this.paidAt = LocalDateTime.now();
            this.orderStatus = OrderStatus.CONFIRMED;
        }
        
        this.updatedAt = LocalDateTime.now();
    }
    
    public void markAsShipped(String trackingNumber, String carrier) {
        this.trackingNumber = trackingNumber;
        this.carrier = carrier;
        this.shippedDate = LocalDateTime.now();
        this.orderStatus = OrderStatus.SHIPPED;
        this.updatedAt = LocalDateTime.now();
    }
    
    public void markAsDelivered() {
        this.deliveredDate = LocalDateTime.now();
        this.orderStatus = OrderStatus.DELIVERED;
        this.updatedAt = LocalDateTime.now();
    }
    
    public void cancel(String reason, String cancelledBy) {
        this.cancellationReason = reason;
        this.cancelledAt = LocalDateTime.now();
        this.cancelledBy = cancelledBy;
        this.orderStatus = OrderStatus.CANCELLED;
        this.updatedAt = LocalDateTime.now();
    }
    
    public void refund(BigDecimal amount, String reason) {
        this.refundAmount = amount;
        this.refundReason = reason;
        this.refundedAt = LocalDateTime.now();
        this.paymentStatus = PaymentStatus.REFUNDED;
        this.orderStatus = OrderStatus.REFUNDED;
        this.updatedAt = LocalDateTime.now();
    }
    
    private static String generateOrderNumber() {
        // Simple generation strategy
        String timestamp = String.valueOf(System.currentTimeMillis()).substring(7);
        String random = UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        return "ORD-" + timestamp + random;
    }
}