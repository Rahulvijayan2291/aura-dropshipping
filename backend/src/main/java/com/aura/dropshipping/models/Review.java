package com.aura.dropshipping.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "reviews")
@CompoundIndex(def = "{'productId': 1, 'userId': 1}", unique = true)
public class Review {
    
    @Id
    private String id;
    
    @Indexed
    private String productId;
    
    @Indexed
    private String userId;
    
    private String userName;
    private String userEmail;
    
    private int rating;
    private String title;
    private String comment;
    
    private List<String> images;
    
    private boolean verifiedPurchase;
    private String orderId;
    
    private int helpfulVotes;
    private int unhelpfulVotes;
    
    private boolean approved;
    private boolean featured;
    
    private String adminResponse;
    private LocalDateTime responseDate;
    
    @CreatedDate
    private LocalDateTime createdAt;
    
    @LastModifiedDate
    private LocalDateTime updatedAt;
}