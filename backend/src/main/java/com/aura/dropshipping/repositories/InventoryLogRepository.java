package com.aura.dropshipping.repositories;

import com.aura.dropshipping.models.InventoryLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.Aggregation;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Repository
public interface InventoryLogRepository extends MongoRepository<InventoryLog, String> {

    // =====================================
    // BASIC FINDERS
    // =====================================

    List<InventoryLog> findByProductId(String productId);

    List<InventoryLog> findByProductIdOrderByTimestampDesc(String productId);

    Page<InventoryLog> findByProductId(String productId, Pageable pageable);

    List<InventoryLog> findByOrderId(String orderId);

    List<InventoryLog> findByReason(String reason);

    List<InventoryLog> findByTimestampBetween(LocalDateTime start, LocalDateTime end);

    long countByProductIdAndTimestampAfter(String productId, LocalDateTime timestamp);

    // =====================================
    // ANALYTICS
    // =====================================

    @Aggregation(pipeline = {
        "{ $match: { timestamp: { $gte: ?0, $lte: ?1 } } }",
        "{ $group: { _id: '$reason', count: { $sum: 1 }, totalChange: { $sum: '$changeAmount' } } }"
    })
    List<Map<String, Object>> getInventoryChangeSummary(LocalDateTime start, LocalDateTime end);
}
