package com.aura.dropshipping.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.ArrayList;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "users")
public class User implements UserDetails {
    
    @Id
    private String id;
    
    @Indexed(unique = true)
    private String email;
    
    private String password;
    private String firstName;
    private String lastName;
    private String phone;
    
    @Builder.Default
    private List<String> roles = new ArrayList<>();
    
    private Address address;
    private String storeName;
    private String storeLogo;
    private String storeDescription;
    private PaymentInfo paymentInfo;
    private AccountStatus status;
    private String profileImage;
    private String resetToken;
    private LocalDateTime resetTokenExpiry;
    private String emailVerificationToken;
    private boolean emailVerified;
    
    @Builder.Default
    private int failedLoginAttempts = 0;
    
    private LocalDateTime lastLoginAt;
    private String lastLoginIp;
    
    @CreatedDate
    private LocalDateTime createdAt;
    
    @LastModifiedDate
    private LocalDateTime updatedAt;
    
    private boolean active;
    private boolean deleted;
    
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return roles.stream()
            .map(SimpleGrantedAuthority::new)
            .toList();
    }
    
    @Override
    public String getUsername() {
        return email;
    }
    
    @Override
    public String getPassword() {
        return password;
    }
    
    @Override
    public boolean isAccountNonExpired() {
        return true;
    }
    
    @Override
    public boolean isAccountNonLocked() {
        return status != AccountStatus.LOCKED;
    }
    
    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }
    
    @Override
    public boolean isEnabled() {
        return active && emailVerified;
    }
    
    public enum AccountStatus {
        ACTIVE, LOCKED, SUSPENDED, PENDING_VERIFICATION
    }
}


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
class PaymentInfo {
    private String stripeCustomerId;
    private String paypalEmail;
    private String bankAccountLast4;
    private List<PaymentMethod> paymentMethods;
}

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
class PaymentMethod {
    private String id;
    private String type; // CARD, PAYPAL, BANK
    private String last4;
    private String brand;
    private int expiryMonth;
    private int expiryYear;
    private boolean isDefault;
}