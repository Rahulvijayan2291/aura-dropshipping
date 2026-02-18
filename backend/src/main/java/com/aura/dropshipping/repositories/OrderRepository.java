package com.aura.dropshipping.repositories;

import com.aura.dropshipping.models.Order;
import lombok.Data;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.Aggregation;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public interface OrderRepository extends MongoRepository<Order, String> {

    // =====================================
    // BASIC FINDERS
    // =====================================

    Optional<Order> findByOrderNumber(String orderNumber);

    Page<Order> findByUserId(String userId, Pageable pageable);

    Page<Order> findByOrderStatus(Order.OrderStatus status, Pageable pageable);

    List<Order> findByOrderDateBetween(LocalDateTime start, LocalDateTime end);

    @Query("{ 'paymentStatus': 'PENDING', 'orderDate': { $lt: ?0 } }")
    List<Order> findExpiredOrders(LocalDateTime cutoff);

    @Query(value = "{ 'paymentStatus': ?0 }", count = true)
    long countByPaymentStatus(Order.PaymentStatus status);

    @Query(value = "{ 'userId': ?0 }", sort = "{ 'orderDate': -1 }")
    List<Order> findRecentOrdersByUserId(String userId, Pageable pageable);

    @Query(value = "{ 'userId': ?0, 'orderStatus': 'DELIVERED' }", count = true)
    long countCompletedOrdersByUserId(String userId);

    long countByOrderStatus(Order.OrderStatus status);

    @Query(value = "{ 'orderDate': { $gte: ?0, $lte: ?1 } }", count = true)
    long countByOrderDateBetween(LocalDateTime start, LocalDateTime end);

    // =====================================
    // REVENUE & ANALYTICS
    // =====================================

    // Helper class for mapping aggregation results
    @Data
    class RevenueResult {
        private BigDecimal total;
    }

    @Aggregation(pipeline = {
        "{ $match: { orderDate: { $gte: ?0, $lte: ?1 }, paymentStatus: 'PAID' } }",
        "{ $group: { _id: null, totalRevenue: { $sum: '$totalAmount' }, totalOrders: { $sum: 1 } } }"
    })
    Map<String, Object> getRevenueStats(LocalDateTime start, LocalDateTime end);

    // FIX: Returns wrapper class RevenueResult instead of BigDecimal to avoid JDK 16+ reflection issues
    @Aggregation(pipeline = {
        "{ $match: { orderDate: { $gte: ?0, $lte: ?1 }, paymentStatus: 'PAID' } }",
        "{ $group: { _id: null, total: { $sum: '$totalAmount' } } }"
    })
    RevenueResult sumTotalAmountByDateRange(LocalDateTime start, LocalDateTime end);

    @Aggregation(pipeline = {
        "{ $group: { _id: '$orderStatus', count: { $sum: 1 } } }"
    })
    List<Map<String, Object>> getOrderStatusDistribution();

    @Aggregation(pipeline = {
        "{ $match: { orderDate: { $gte: ?0, $lte: ?1 } } }",
        "{ $group: { _id: '$orderStatus', count: { $sum: 1 } } }"
    })
    List<Map<String, Object>> getOrderStatusDistribution(LocalDateTime start, LocalDateTime end);

    @Aggregation(pipeline = {
        "{ $match: { orderDate: { $gte: ?0, $lte: ?1 } } }",
        "{ $group: { _id: '$paymentMethod', count: { $sum: 1 } } }"
    })
    List<Map<String, Object>> getPaymentMethodDistribution(LocalDateTime start, LocalDateTime end);

    @Aggregation(pipeline = {
        "{ $match: { orderDate: { $gte: ?0, $lte: ?1 } } }",
        "{ $unwind: '$items' }",
        "{ $group: { _id: '$items.productId', totalSold: { $sum: '$items.quantity' }, revenue: { $sum: '$items.totalPrice' } } }",
        "{ $sort: { totalSold: -1 } }",
        "{ $limit: ?2 }"
    })
    List<Map<String, Object>> findTopSellingProducts(LocalDateTime start, LocalDateTime end, int limit);

    // =====================================
    // CUSTOMER ANALYTICS
    // =====================================

    @Aggregation(pipeline = {
        "{ $match: { orderDate: { $gte: ?0, $lte: ?1 } } }",
        "{ $group: { _id: '$userId' } }",
        "{ $count: 'count' }"
    })
    Long countDistinctCustomersByOrderDateBetween(LocalDateTime start, LocalDateTime end);

    @Aggregation(pipeline = {
        "{ $match: { orderDate: { $gte: ?0, $lte: ?1 } } }",
        "{ $group: { _id: '$userId' } }"
    })
    List<String> findDistinctCustomerIdsByOrderDateBetween(LocalDateTime start, LocalDateTime end);

    @Aggregation(pipeline = {
        "{ $match: { orderDate: { $gte: ?0 } } }",
        "{ $group: { _id: '$userId' } }",
        "{ $count: 'count' }"
    })
    Long countDistinctCustomersByOrderDateAfter(LocalDateTime date);

    long countByOrderDateBefore(LocalDateTime date);

    // =====================================
    // DASHBOARD SHORTCUTS
    // =====================================

    List<Order> findTop10ByOrderByOrderDateDesc();

    List<Order> findTop5ByOrderByOrderDateDesc();
}