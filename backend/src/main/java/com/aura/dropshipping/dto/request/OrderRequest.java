package com.aura.dropshipping.dto.request;

import com.aura.dropshipping.models.Order;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderRequest {
    
    @NotEmpty(message = "Order items cannot be empty")
    @Valid
    private List<OrderItemRequest> items;
    
    @NotNull(message = "Shipping address is required")
    @Valid
    private AddressRequest shippingAddress;
    
    @Valid
    private AddressRequest billingAddress;
    
    private boolean sameAsShipping = true;
    
    private String discountCode;
    private BigDecimal discountAmount;
    
    @NotNull(message = "Shipping amount is required")
    @Positive(message = "Shipping amount must be positive")
    private BigDecimal shippingAmount;
    
    @NotNull(message = "Tax amount is required")
    @Positive(message = "Tax amount must be positive")
    private BigDecimal taxAmount;
    
    @NotBlank(message = "Payment method is required")
    private String paymentMethod;
    
    private String paymentMethodId;
    private String paymentIntentId;
    
    private String notes;
    
    private String ipAddress;
    private String userAgent;
    
    private boolean isGift;
    private String giftMessage;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrderItemRequest {
        
        @NotBlank(message = "Product ID is required")
        private String productId;
        
        @NotNull(message = "Quantity is required")
        @Positive(message = "Quantity must be greater than 0")
        private Integer quantity;
        
        private Map<String, String> selectedOptions;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AddressRequest {
        
        @NotBlank(message = "Street address is required")
        private String street;
        
        private String street2;
        
        @NotBlank(message = "City is required")
        private String city;
        
        @NotBlank(message = "State is required")
        private String state;
        
        @NotBlank(message = "Zip code is required")
        private String zipCode;
        
        @NotBlank(message = "Country is required")
        private String country;
        
        @NotBlank(message = "Full name is required")
        private String fullName;
        
        @NotBlank(message = "Phone number is required")
        private String phone;
        
        @Email(message = "Invalid email format")
        private String email;
    }
}