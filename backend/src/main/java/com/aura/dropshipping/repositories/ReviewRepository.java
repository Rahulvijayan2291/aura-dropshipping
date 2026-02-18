package com.aura.dropshipping.repositories;

import com.aura.dropshipping.models.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Aggregation;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReviewRepository extends MongoRepository<Review, String> {
    
    Page<Review> findByProductId(String productId, Pageable pageable);
    
    List<Review> findByProductIdAndApprovedTrue(String productId);
    
    Optional<Review> findByProductIdAndUserId(String productId, String userId);
    
    Page<Review> findByUserId(String userId, Pageable pageable);
    
    long countByProductIdAndRating(String productId, int rating);
    
    @Aggregation(pipeline = {
        "{ $match: { productId: ?0, approved: true } }",
        "{ $group: { _id: null, avgRating: { $avg: '$rating' }, count: { $sum: 1 } } }"
    })
    ReviewSummary getReviewSummary(String productId);
    
    interface ReviewSummary {
        Double getAvgRating();
        Integer getCount();
    }
}