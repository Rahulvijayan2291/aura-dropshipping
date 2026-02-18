package com.aura.dropshipping.repositories;

import com.aura.dropshipping.models.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.Aggregation;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public interface ProductRepository extends MongoRepository<Product, String> {

    Optional<Product> findBySku(String sku);

    Optional<Product> findBySlug(String slug);

    Page<Product> findByActiveTrue(Pageable pageable);

    Page<Product> findByCategoryIdAndActiveTrue(String categoryId, Pageable pageable);

    Page<Product> findBySupplierId(String supplierId, Pageable pageable);

    List<Product> findByFeaturedTrueAndActiveTrue();

    @Query("{ $text: { $search: ?0 } }")
    Page<Product> searchProducts(String keyword, Pageable pageable);

    List<Product> findBySoldCountGreaterThan(int minSold);

    @Query(value = "{ 'supplierId': ?0, 'active': true }", fields = "{ 'sku': 1, 'name': 1, 'quantity': 1, 'sellingPrice': 1 }")
    List<Product> findSupplierInventorySummary(String supplierId);

    // Additional methods for ProductRepository

    @Query(value = "{ 'supplierId': ?0 }")
    List<Product> findBySupplierId(String supplierId);

    @Query(value = "{ 'soldCount': { $gt: 0 } }", sort = "{ 'soldCount': -1 }")
    List<Product> findTopBySoldCount(Pageable pageable);

    @Query(value = "{ 'active': true, 'quantity': { $lt: '$lowStockThreshold' } }")
    List<Product> findLowStockProducts();

    @Query(value = "{ 'active': true, 'quantity': { $lte: 0 } }")
    List<Product> findOutOfStockProducts();

    @Query(value = "{ 'categoryId': ?0, 'active': true }", sort = "{ 'soldCount': -1 }")
    List<Product> findTopSellingByCategory(String categoryId, Pageable pageable);

    @Aggregation(pipeline = {
            "{ $match: { active: true } }",
            "{ $group: { _id: '$categoryName', count: { $sum: 1 }, totalValue: { $sum: { $multiply: ['$quantity', '$costPrice'] } } } }"
    })
    List<Map<String, Object>> getCategorySummary();
}