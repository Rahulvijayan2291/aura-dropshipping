package com.aura.dropshipping.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "inventory_logs")
public class InventoryLog {
    
    @Id
    private String id;
    
    private String productId;
    
    // --- FIX: Added missing field ---
    private String orderId;
    
    private int oldQuantity;
    private int newQuantity;
    private int changeAmount;
    private String reason; // e.g., "ORDER_CONFIRMED", "RESTOCK", "CORRECTION"
    private LocalDateTime timestamp;
}