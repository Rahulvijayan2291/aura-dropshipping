package com.aura.dropshipping.controllers;

import com.aura.dropshipping.dto.response.DashboardResponse;
import com.aura.dropshipping.models.Order;
import com.aura.dropshipping.models.Product;
import com.aura.dropshipping.models.User;
import com.aura.dropshipping.services.AdminService;
import com.aura.dropshipping.services.AnalyticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
@Tag(name = "Admin", description = "Admin management endpoints")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    
    private final AdminService adminService;
    private final AnalyticsService analyticsService;
    
    @GetMapping("/dashboard")
    @Operation(summary = "Get admin dashboard data")
    public ResponseEntity<DashboardResponse> getDashboard() {
        return ResponseEntity.ok(adminService.getDashboardData());
    }
    
    @GetMapping("/users")
    @Operation(summary = "Get all users with pagination")
    public ResponseEntity<Page<User>> getAllUsers(Pageable pageable) {
        return ResponseEntity.ok(adminService.getAllUsers(pageable));
    }
    
    @GetMapping("/users/{id}")
    @Operation(summary = "Get user by ID")
    public ResponseEntity<User> getUser(@PathVariable String id) {
        return ResponseEntity.ok(adminService.getUser(id));
    }
    
    @PutMapping("/users/{id}/role")
    @Operation(summary = "Update user role")
    public ResponseEntity<User> updateUserRole(
            @PathVariable String id,
            @RequestParam String role) {
        return ResponseEntity.ok(adminService.updateUserRole(id, role));
    }
    
    @PutMapping("/users/{id}/status")
    @Operation(summary = "Toggle user status")
    public ResponseEntity<User> toggleUserStatus(@PathVariable String id) {
        return ResponseEntity.ok(adminService.toggleUserStatus(id));
    }
    
    @GetMapping("/orders")
    @Operation(summary = "Get all orders")
    public ResponseEntity<Page<Order>> getAllOrders(Pageable pageable) {
        return ResponseEntity.ok(adminService.getAllOrders(pageable));
    }
    
    @GetMapping("/products/low-stock")
    @Operation(summary = "Get low stock products")
    public ResponseEntity<List<Product>> getLowStockProducts() {
        return ResponseEntity.ok(adminService.getLowStockProducts());
    }
    
    @GetMapping("/analytics/sales")
    @Operation(summary = "Get sales analytics")
    public ResponseEntity<Map<String, Object>> getSalesAnalytics(
            @RequestParam String period) {
        return ResponseEntity.ok(analyticsService.getSalesAnalytics(period));
    }
    
    @GetMapping("/analytics/top-products")
    @Operation(summary = "Get top selling products")
    public ResponseEntity<List<Map<String, Object>>> getTopProducts(
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(analyticsService.getTopProducts(limit));
    }
    
    @GetMapping("/system/stats")
    @Operation(summary = "Get system statistics")
    public ResponseEntity<Map<String, Object>> getSystemStats() {
        return ResponseEntity.ok(adminService.getSystemStats());
    }
}