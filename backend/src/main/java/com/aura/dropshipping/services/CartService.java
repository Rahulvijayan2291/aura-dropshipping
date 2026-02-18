package com.aura.dropshipping.services;

import com.aura.dropshipping.dto.request.OrderRequest;
import com.aura.dropshipping.exceptions.BadRequestException;
import com.aura.dropshipping.exceptions.ResourceNotFoundException;
import com.aura.dropshipping.models.Cart;
import com.aura.dropshipping.models.CartItem;
import com.aura.dropshipping.models.Product;
import com.aura.dropshipping.repositories.CartRepository;
import com.aura.dropshipping.repositories.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class CartService {
    
    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final InventoryService inventoryService;
    private final CouponService couponService;
    
    @Cacheable(value = "carts", key = "#userId != null ? #userId : #sessionId")
    public Cart getCart(String userId, String sessionId) {
        if (userId != null) {
            return cartRepository.findByUserId(userId)
                .orElseGet(() -> createCart(userId, null));
        } else {
            return cartRepository.findBySessionId(sessionId)
                .orElseGet(() -> createCart(null, sessionId));
        }
    }
    
    @Transactional
    public Cart createCart(String userId, String sessionId) {
        Cart cart = Cart.builder()
            .userId(userId)
            .sessionId(sessionId != null ? sessionId : generateSessionId())
            .items(new ArrayList<>())
            .subtotal(BigDecimal.ZERO)
            .total(BigDecimal.ZERO)
            .itemCount(0)
            .currency("USD")
            .exchangeRate(BigDecimal.ONE)
            .isActive(true)
            .isConvertedToOrder(false)
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .expiresAt(LocalDateTime.now().plusDays(7))
            .build();
        
        return cartRepository.save(cart);
    }
    
    @CacheEvict(value = "carts", key = "#userId != null ? #userId : #sessionId")
    @Transactional
    public Cart addToCart(String userId, String sessionId, String productId, int quantity, 
                          Map<String, String> selectedOptions) {
        
        Cart cart = getCart(userId, sessionId);
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + productId));
        
        // Validate product availability
        if (!product.isActive()) {
            throw new BadRequestException("Product is not available for purchase");
        }
        
        // Check inventory
        if (!inventoryService.checkAvailability(productId, quantity)) {
            throw new BadRequestException("Product is out of stock or insufficient quantity. Available: " + 
                product.getAvailableQuantity());
        }
        
        // Validate quantity limits
        if (quantity > product.getQuantity()) {
            throw new BadRequestException("Cannot add more than " + product.getQuantity() + " units");
        }
        
        // Create cart item
        CartItem cartItem = CartItem.builder()
            .id(UUID.randomUUID().toString())
            .productId(product.getId())
            .name(product.getName())
            .sku(product.getSku())
            .slug(product.getSlug())
            .image(product.getImages() != null && !product.getImages().isEmpty() ? 
                product.getImages().get(0) : null)
            .unitPrice(product.getSellingPrice())
            .compareAtPrice(product.getCompareAtPrice())
            .quantity(quantity)
            .totalPrice(product.getSellingPrice().multiply(BigDecimal.valueOf(quantity)))
            .supplierId(product.getSupplierId())
            .supplierName(product.getSupplierName())
            .supplierSku(product.getSupplierSku())
            .selectedOptions(selectedOptions)
            .addedAt(LocalDateTime.now())
            .build();
        
        cart.addItem(cartItem);
        cart.setUpdatedAt(LocalDateTime.now());
        
        return cartRepository.save(cart);
    }
    
    @CacheEvict(value = "carts", key = "#userId != null ? #userId : #sessionId")
    @Transactional
    public Cart updateCartItem(String userId, String sessionId, String productId, int quantity) {
        return updateCartItem(userId, sessionId, productId, null, quantity);
    }
    
    @CacheEvict(value = "carts", key = "#userId != null ? #userId : #sessionId")
    @Transactional
    public Cart updateCartItem(String userId, String sessionId, String productId, 
                               Map<String, String> options, int quantity) {
        
        if (quantity <= 0) {
            return removeFromCart(userId, sessionId, productId, options);
        }
        
        Cart cart = getCart(userId, sessionId);
        
        // Validate inventory
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        
        if (!inventoryService.checkAvailability(productId, quantity)) {
            throw new BadRequestException("Insufficient stock. Available: " + product.getAvailableQuantity());
        }
        
        cart.updateItemQuantity(productId, options, quantity);
        cart.setUpdatedAt(LocalDateTime.now());
        
        return cartRepository.save(cart);
    }
    
    @CacheEvict(value = "carts", key = "#userId != null ? #userId : #sessionId")
    @Transactional
    public Cart removeFromCart(String userId, String sessionId, String productId) {
        return removeFromCart(userId, sessionId, productId, null);
    }
    
    @CacheEvict(value = "carts", key = "#userId != null ? #userId : #sessionId")
    @Transactional
    public Cart removeFromCart(String userId, String sessionId, String productId, Map<String, String> options) {
        Cart cart = getCart(userId, sessionId);
        
        if (options != null) {
            cart.removeItem(productId, options);
        } else {
            cart.removeItem(productId);
        }
        
        cart.setUpdatedAt(LocalDateTime.now());
        
        return cartRepository.save(cart);
    }
    
    @CacheEvict(value = "carts", key = "#userId != null ? #userId : #sessionId")
    @Transactional
    public void clearCart(String userId, String sessionId) {
        Cart cart = getCart(userId, sessionId);
        cart.clear();
        cartRepository.save(cart);
    }
    
    @CacheEvict(value = "carts", key = "#userId != null ? #userId : #sessionId")
    @Transactional
    public Cart applyCoupon(String userId, String sessionId, String couponCode) {
        Cart cart = getCart(userId, sessionId);
        
        if (cart.getItems().isEmpty()) {
            throw new BadRequestException("Cart is empty");
        }
        
        // Validate coupon
        var couponValidation = couponService.validateCoupon(couponCode, cart.getSubtotal());
        
        if (!couponValidation.isValid()) {
            throw new BadRequestException(couponValidation.getMessage());
        }
        
        // Apply coupon
        cart.setCouponCode(couponCode);
        cart.setCouponId(couponValidation.getCouponId());
        cart.setCouponDiscount(couponValidation.getDiscountAmount());
        cart.setUpdatedAt(LocalDateTime.now());
        
        cart.calculateTotals();
        
        return cartRepository.save(cart);
    }
    
    @CacheEvict(value = "carts", key = "#userId != null ? #userId : #sessionId")
    @Transactional
    public Cart removeCoupon(String userId, String sessionId) {
        Cart cart = getCart(userId, sessionId);
        
        cart.setCouponCode(null);
        cart.setCouponId(null);
        cart.setCouponDiscount(null);
        cart.setUpdatedAt(LocalDateTime.now());
        
        cart.calculateTotals();
        
        return cartRepository.save(cart);
    }
    
    @CacheEvict(value = "carts", key = "#userId != null ? #userId : #sessionId")
    @Transactional
    public Cart updateShipping(String userId, String sessionId, BigDecimal shippingAmount) {
        Cart cart = getCart(userId, sessionId);
        cart.setShippingAmount(shippingAmount);
        cart.calculateTotals();
        cart.setUpdatedAt(LocalDateTime.now());
        
        return cartRepository.save(cart);
    }
    
    @CacheEvict(value = "carts", key = "#userId != null ? #userId : #sessionId")
    @Transactional
    public Cart updateTax(String userId, String sessionId, BigDecimal taxAmount) {
        Cart cart = getCart(userId, sessionId);
        cart.setTaxAmount(taxAmount);
        cart.calculateTotals();
        cart.setUpdatedAt(LocalDateTime.now());
        
        return cartRepository.save(cart);
    }
    
    public int getCartItemCount(String userId, String sessionId) {
        Cart cart = getCart(userId, sessionId);
        return cart.getItemCount();
    }
    
    public BigDecimal getCartTotal(String userId, String sessionId) {
        Cart cart = getCart(userId, sessionId);
        return cart.getTotal();
    }
    
    @Transactional
    public Cart mergeCarts(String anonymousSessionId, String authenticatedUserId) {
        Optional<Cart> anonymousCart = cartRepository.findBySessionId(anonymousSessionId);
        Cart userCart = getCart(authenticatedUserId, null);
        
        anonymousCart.ifPresent(anonCart -> {
            // Merge items
            anonCart.getItems().forEach(item -> {
                addToCart(authenticatedUserId, null, 
                    item.getProductId(), item.getQuantity(), item.getSelectedOptions());
            });
            
            // Delete anonymous cart
            cartRepository.delete(anonCart);
        });
        
        return userCart;
    }
    
    public void validateCartForCheckout(String userId, String sessionId) {
        Cart cart = getCart(userId, sessionId);
        
        if (cart.getItems().isEmpty()) {
            throw new BadRequestException("Cart is empty");
        }
        
        // Validate each item
        for (CartItem item : cart.getItems()) {
            Product product = productRepository.findById(item.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + item.getProductId()));
            
            if (!product.isActive()) {
                throw new BadRequestException("Product " + product.getName() + " is no longer available");
            }
            
            if (!inventoryService.checkAvailability(product.getId(), item.getQuantity())) {
                throw new BadRequestException("Product " + product.getName() + 
                    " has insufficient stock. Available: " + product.getAvailableQuantity());
            }
            
            // Check if price changed
            if (product.getSellingPrice().compareTo(item.getUnitPrice()) != 0) {
                item.setUnitPrice(product.getSellingPrice());
                item.calculateTotal();
            }
        }
        
        cart.calculateTotals();
        cartRepository.save(cart);
    }
    
    @Transactional
    public void markCartAsConverted(String cartId, String orderId) {
        Cart cart = cartRepository.findById(cartId)
            .orElseThrow(() -> new ResourceNotFoundException("Cart not found"));
        
        cart.setConvertedToOrder(true);
        cart.setConvertedOrderId(orderId);
        cart.setExpiresAt(LocalDateTime.now());
        cart.setUpdatedAt(LocalDateTime.now());
        
        cartRepository.save(cart);
    }
    
    @Scheduled(cron = "0 0 2 * * *") // Run at 2 AM daily
    @Transactional
    public void cleanupExpiredCarts() {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(7);
        List<Cart> expiredCarts = cartRepository.findByExpiresAtBefore(cutoff);
        
        int deletedCount = expiredCarts.size();
        cartRepository.deleteAll(expiredCarts);
        
        log.info("Cleaned up {} expired carts", deletedCount);
    }
    
    private String generateSessionId() {
        return "SESS-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
    }
}