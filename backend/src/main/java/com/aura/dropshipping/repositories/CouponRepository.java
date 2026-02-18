package com.aura.dropshipping.repositories;

import com.aura.dropshipping.models.Coupon;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface CouponRepository extends MongoRepository<Coupon, String> {
    
    Optional<Coupon> findByCode(String code);
    
    List<Coupon> findByActiveTrueAndValidFromBeforeAndValidToAfter(LocalDateTime now);
    
    boolean existsByCode(String code);
}