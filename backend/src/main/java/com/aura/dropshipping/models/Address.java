package com.aura.dropshipping.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Address {
    // Identity fields (Useful for Orders/Shipping)
    private String fullName;
    private String phone;
    private String email;
    
    // Location fields (Common to all)
    private String street;
    private String street2;
    private String city;
    private String state;
    private String zipCode;
    private String country;
    private String province; // Added for broader compatibility
    private String district; // Added for broader compatibility
    
    // Business fields (Useful for B2B/Suppliers)
    private String company;
    private String taxId;
    private String vatNumber;
    
    // Meta fields
    private String addressType; // SHIPPING, BILLING, WAREHOUSE, HEADQUARTERS
    private boolean isDefault;  // Added to track default address

    public String getFormattedAddress() {
        StringBuilder sb = new StringBuilder();
        sb.append(street);
        if (street2 != null && !street2.isEmpty()) {
            sb.append(", ").append(street2);
        }
        sb.append(", ").append(city);
        if (state != null && !state.isEmpty()) {
            sb.append(", ").append(state);
        }
        sb.append(" ").append(zipCode);
        sb.append(", ").append(country);
        return sb.toString();
    }
}