package com.aura.dropshipping.dto.response;

import com.aura.dropshipping.models.Order;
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
public class OrderResponse {
    
    private String id;
    private String orderNumber;
    private String userId;
    private String userEmail;
    private String userName;
    
    private List<OrderItemResponse> items;
    
    private AddressResponse shippingAddress;
    private AddressResponse billingAddress;
    
    private BigDecimal subtotal;
    private BigDecimal discountAmount;
    private String discountCode;
    private BigDecimal taxAmount;
    private BigDecimal shippingAmount;
    private BigDecimal totalAmount;
    private String currency;
    
    private String paymentMethod;
    private Order.PaymentStatus paymentStatus;
    private Order.OrderStatus orderStatus;
    
    private String trackingNumber;
    private String carrier;
    private String shippingMethod;
    
    private LocalDateTime shippedDate;
    private LocalDateTime estimatedDeliveryDate;
    private LocalDateTime deliveredDate;
    
    private String notes;
    private LocalDateTime orderDate;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrderItemResponse {
        private String productId;
        private String name;
        private String sku;
        private String image;
        private int quantity;
        private BigDecimal unitPrice;
        private BigDecimal totalPrice;
        private Map<String, String> selectedOptions;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AddressResponse {
        private String street;
        private String city;
        private String state;
        private String postalCode;
        private String country;
    }
}