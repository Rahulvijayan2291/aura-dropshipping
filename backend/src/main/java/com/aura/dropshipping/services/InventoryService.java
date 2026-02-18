package com.aura.dropshipping.services;

import com.aura.dropshipping.models.InventoryLog;
import com.aura.dropshipping.models.Product;
import com.aura.dropshipping.repositories.InventoryLogRepository;
import com.aura.dropshipping.repositories.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryService {
    
    private final ProductRepository productRepository;
    private final InventoryLogRepository inventoryLogRepository;
    private final EmailService emailService;
    private final SimpMessagingTemplate messagingTemplate;
    
    @Transactional
    public synchronized boolean checkAvailability(String productId, int requestedQuantity) {
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new RuntimeException("Product not found"));
        
        return product.getAvailableQuantity() >= requestedQuantity;
    }
    
    @Transactional
    public synchronized void reserveInventory(String productId, int quantity) {
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new RuntimeException("Product not found"));
        
        product.setReservedQuantity(product.getReservedQuantity() + quantity);
        product.calculateAvailableQuantity();
        productRepository.save(product);
        
        log.info("Reserved {} units for product: {}", quantity, productId);
        
        // Check for low stock after reservation
        if (product.isLowStock()) {
            sendLowStockAlert(product);
        }
    }
    
    @Transactional
    public synchronized void releaseReservedInventory(String productId, int quantity) {
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new RuntimeException("Product not found"));
        
        product.setReservedQuantity(Math.max(0, product.getReservedQuantity() - quantity));
        product.calculateAvailableQuantity();
        productRepository.save(product);
        
        log.info("Released {} reserved units for product: {}", quantity, productId);
    }
    
    @Transactional
    public synchronized void confirmOrderInventory(String productId, int quantity) {
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new RuntimeException("Product not found"));
        
        // Capture old quantity before modification
        int oldQuantity = product.getQuantity();
        
        product.setReservedQuantity(product.getReservedQuantity() - quantity);
        product.setQuantity(product.getQuantity() - quantity);
        product.setSoldCount(product.getSoldCount() + quantity);
        product.calculateAvailableQuantity();
        productRepository.save(product);
        
        // Capture new quantity
        int newQuantity = product.getQuantity();
        
        // Log with generic reason (Order ID usually handled at higher level or passed in overloaded method)
        logInventoryChange(productId, null, oldQuantity, newQuantity, -quantity, "ORDER_CONFIRMED");
        
        log.info("Confirmed order: removed {} units from inventory for product: {}", quantity, productId);
    }
    
    // --- Existing method signature kept for backward compatibility ---
    @Transactional
    public void logInventoryChange(String productId, int oldQuantity, int newQuantity, 
                                   int changeAmount, String reason) {
        logInventoryChange(productId, null, oldQuantity, newQuantity, changeAmount, reason);
    }

    // --- FIX: Main method accepting orderId ---
    @Transactional
    public void logInventoryChange(String productId, String orderId, int oldQuantity, int newQuantity, 
                                   int changeAmount, String reason) {
        InventoryLog logEntry = InventoryLog.builder()
            .productId(productId)
            .orderId(orderId) // Fix: Set the order ID
            .oldQuantity(oldQuantity)
            .newQuantity(newQuantity)
            .changeAmount(changeAmount)
            .reason(reason)
            .timestamp(LocalDateTime.now())
            .build();
        
        inventoryLogRepository.save(logEntry);
    }
    
    @Scheduled(fixedDelay = 3600000) // Run every hour
    public void checkLowStockAlerts() {
        log.info("Running low stock check...");
        
        List<Product> lowStockProducts = productRepository.findLowStockProducts();
        
        if (!lowStockProducts.isEmpty()) {
            lowStockProducts.forEach(this::sendLowStockAlert);
            
            // Send real-time notification
            messagingTemplate.convertAndSend("/topic/inventory", 
                lowStockProducts.size() + " products are low on stock");
        }
    }
    
    @Scheduled(cron = "0 0 0 * * *") // Run at midnight
    public void syncSupplierInventory() {
        log.info("Running supplier inventory sync...");
        // Implementation for syncing with suppliers
    }
    
    private void sendLowStockAlert(Product product) {
        log.warn("Low stock alert for product: {} (SKU: {}), Available: {}", 
            product.getName(), product.getSku(), product.getAvailableQuantity());
        
        // Send email to admin
        emailService.sendLowStockAlert(product);
        
        // Send real-time notification
        messagingTemplate.convertAndSend("/topic/inventory/alerts", 
            "Low stock: " + product.getName() + " - " + product.getAvailableQuantity() + " left");
    }
}