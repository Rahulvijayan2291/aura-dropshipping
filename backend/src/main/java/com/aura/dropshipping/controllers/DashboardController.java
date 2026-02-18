package com.aura.dropshipping.controllers;

import com.aura.dropshipping.dto.response.DashboardResponse;
import com.aura.dropshipping.services.AdminService;
import com.aura.dropshipping.services.AnalyticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard", description = "Dashboard endpoints")
@CrossOrigin(origins = "${app.cors.allowed-origins}")
public class DashboardController {
    
    private final AdminService adminService;
    private final AnalyticsService analyticsService;
    
    @GetMapping("/stats")
    @PreAuthorize("hasAnyRole('ADMIN', 'SELLER')")
    @Operation(summary = "Get dashboard statistics")
    public ResponseEntity<DashboardResponse> getDashboardStats() {
        return ResponseEntity.ok(adminService.getDashboardData());
    }
    
    @GetMapping("/analytics/sales")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get sales analytics")
    public ResponseEntity<Map<String, Object>> getSalesAnalytics(
            @RequestParam(defaultValue = "month") String period) {
        return ResponseEntity.ok(analyticsService.getSalesAnalytics(period));
    }
    
    @GetMapping("/analytics/customers")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get customer analytics")
    public ResponseEntity<Map<String, Object>> getCustomerAnalytics(
            @RequestParam(defaultValue = "month") String period) {
        return ResponseEntity.ok(analyticsService.getCustomerAnalytics(period));
    }
    
    @GetMapping("/analytics/inventory")
    @PreAuthorize("hasAnyRole('ADMIN', 'SELLER')")
    @Operation(summary = "Get inventory analytics")
    public ResponseEntity<Map<String, Object>> getInventoryAnalytics() {
        return ResponseEntity.ok(analyticsService.getInventoryAnalytics());
    }
    
    @GetMapping("/analytics/top-products")
    @PreAuthorize("hasAnyRole('ADMIN', 'SELLER')")
    @Operation(summary = "Get top selling products")
    public ResponseEntity<List<Map<String, Object>>> getTopProducts(
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(analyticsService.getTopProducts(limit));
    }
    
    @GetMapping("/analytics/forecast")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get sales forecast")
    public ResponseEntity<List<Map<String, Object>>> getSalesForecast(
            @RequestParam(defaultValue = "7") int days) {
        return ResponseEntity.ok(analyticsService.getSalesForecast(days));
    }
}