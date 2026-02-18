package com.aura.dropshipping.dto.request;

import com.aura.dropshipping.models.Supplier;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
public class SupplierRequest {
    
    @NotBlank(message = "Supplier name is required")
    private String name;
    
    private String description;
    private String logo;
    private String website;
    
    private String apiEndpoint;
    private String apiKey;
    private String apiSecret;
    private Supplier.ApiType apiType;
    private String apiVersion;
    
    private ContactInfo contactInfo;
    private Address address;
    
    private List<String> categories;
    
    private Map<String, String> shippingMethods;
    private Map<String, BigDecimal> shippingRates;
    private Integer averageDeliveryDays;
    
    private Integer minOrderQuantity;
    private BigDecimal minOrderAmount;
    private BigDecimal commission;
    
    private String paymentTerms;
    private String returnPolicy;
    private String warrantyInfo;
    
    private boolean autoSync;
    private String syncFrequency;
    
    @Data
    public static class ContactInfo {
        private String primaryContact;
        
        @Email(message = "Invalid email format")
        private String email;
        
        private String phone;
        private String alternatePhone;
        private String supportEmail;
        private String supportPhone;
    }
    
    @Data
    public static class Address {
        private String street;
        private String street2;
        private String city;
        private String state;
        private String zipCode;
        private String country;
    }
}