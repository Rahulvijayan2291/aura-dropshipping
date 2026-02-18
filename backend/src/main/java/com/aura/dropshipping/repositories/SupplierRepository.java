package com.aura.dropshipping.repositories;

import com.aura.dropshipping.models.Supplier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface SupplierRepository extends MongoRepository<Supplier, String> {
    
    Optional<Supplier> findBySupplierCode(String supplierCode);
    
    Optional<Supplier> findByName(String name);
    
    List<Supplier> findByStatus(Supplier.SupplierStatus status);
    
    Page<Supplier> findByActiveTrue(Pageable pageable);
    
    // --- FIX: Added missing method ---
    List<Supplier> findByActiveTrueAndAutoSyncTrue();
    
    @Query("{ 'categories': { $in: [?0] } }")
    List<Supplier> findByCategory(String category);
    
    List<Supplier> findByLastSyncAtBefore(LocalDateTime dateTime);
    
    @Query("{ 'rating': { $gte: ?0 } }")
    List<Supplier> findTopRatedSuppliers(double minRating);
    
    long countByStatus(Supplier.SupplierStatus status);
    
    @Query("{ 'name': { $regex: ?0, $options: 'i' } }")
    Page<Supplier> searchSuppliers(String keyword, Pageable pageable);
}