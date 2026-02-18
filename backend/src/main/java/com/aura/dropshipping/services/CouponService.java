package com.aura.dropshipping.services;

import com.aura.dropshipping.exceptions.BadRequestException;
import com.aura.dropshipping.models.Coupon;
import com.aura.dropshipping.repositories.CouponRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class CouponService {
    
    private final CouponRepository couponRepository;
    
    @Cacheable(value = "coupons", key = "#code")
    public CouponValidationResult validateCoupon(String code, BigDecimal orderAmount) {
        Coupon coupon = couponRepository.findByCode(code)
            .orElse(null);
        
        if (coupon == null) {
            return CouponValidationResult.invalid("Invalid coupon code");
        }
        
        // Check if coupon is active
        if (!coupon.isActive()) {
            return CouponValidationResult.invalid("This coupon is no longer active");
        }
        
        // Check date range
        LocalDateTime now = LocalDateTime.now();
        if (coupon.getValidFrom() != null && now.isBefore(coupon.getValidFrom())) {
            return CouponValidationResult.invalid("This coupon is not yet active");
        }
        
        if (coupon.getValidTo() != null && now.isAfter(coupon.getValidTo())) {
            return CouponValidationResult.invalid("This coupon has expired");
        }
        
        // Check minimum order amount
        if (coupon.getMinimumOrderAmount() != null && 
            orderAmount.compareTo(coupon.getMinimumOrderAmount()) < 0) {
            return CouponValidationResult.invalid(
                "Minimum order amount of " + coupon.getMinimumOrderAmount() + " required");
        }
        
        // Check maximum discount amount
        BigDecimal discountAmount = calculateDiscount(coupon, orderAmount);
        
        if (coupon.getMaximumDiscountAmount() != null && 
            discountAmount.compareTo(coupon.getMaximumDiscountAmount()) > 0) {
            discountAmount = coupon.getMaximumDiscountAmount();
        }
        
        // Check usage limits
        if (coupon.getUsageLimit() != null && coupon.getUsageCount() >= coupon.getUsageLimit()) {
            return CouponValidationResult.invalid("This coupon has reached its usage limit");
        }
        
        return CouponValidationResult.valid(coupon.getId(), discountAmount);
    }
    
    private BigDecimal calculateDiscount(Coupon coupon, BigDecimal orderAmount) {
        switch (coupon.getDiscountType()) {
            case PERCENTAGE:
                return orderAmount
                    .multiply(coupon.getDiscountValue())
                    .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
            case FIXED_AMOUNT:
                return coupon.getDiscountValue();
            case FREE_SHIPPING:
                return BigDecimal.ZERO; // Handled separately
            default:
                return BigDecimal.ZERO;
        }
    }
    
    public static class CouponValidationResult {
        private final boolean valid;
        private final String message;
        private final String couponId;
        private final BigDecimal discountAmount;
        
        private CouponValidationResult(boolean valid, String message, String couponId, BigDecimal discountAmount) {
            this.valid = valid;
            this.message = message;
            this.couponId = couponId;
            this.discountAmount = discountAmount;
        }
        
        public static CouponValidationResult valid(String couponId, BigDecimal discountAmount) {
            return new CouponValidationResult(true, null, couponId, discountAmount);
        }
        
        public static CouponValidationResult invalid(String message) {
            return new CouponValidationResult(false, message, null, null);
        }
        
        public boolean isValid() { return valid; }
        public String getMessage() { return message; }
        public String getCouponId() { return couponId; }
        public BigDecimal getDiscountAmount() { return discountAmount; }
    }
}