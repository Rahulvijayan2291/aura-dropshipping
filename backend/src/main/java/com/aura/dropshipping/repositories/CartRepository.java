package com.aura.dropshipping.repositories;

import com.aura.dropshipping.models.Cart;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface CartRepository extends MongoRepository<Cart, String> {
    
    Optional<Cart> findByUserId(String userId);
    
    // --- ADDED THIS METHOD ---
    Optional<Cart> findBySessionId(String sessionId);
    
    Optional<Cart> findByUserIdAndId(String userId, String cartId);
    
    @Query("{ 'userId': { $in: ?0 } }")
    List<Cart> findByUserIds(List<String> userIds);
    
    List<Cart> findByExpiresAtBefore(LocalDateTime dateTime);
    
    @Query(value = "{ 'expiresAt': { $lt: ?0 } }", delete = true)
    void deleteExpiredCarts(LocalDateTime dateTime);
    
    long countByUserIdIsNotNull();
    
    long countByExpiresAtAfter(LocalDateTime dateTime);
    
    @Query("{ 'items.productId': ?0 }")
    List<Cart> findByProductId(String productId);
}