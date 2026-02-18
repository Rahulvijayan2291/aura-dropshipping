package com.aura.dropshipping.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardResponse {
    
    // Summary Stats
    private SummaryStats summaryStats;
    
    // Sales Data
    private SalesData salesData;
    
    // Inventory Data
    private InventoryData inventoryData;
    
    // Order Data
    private OrderData orderData;
    
    // Customer Data
    private CustomerData customerData;
    
    // Recent Activities
    private List<ActivityDTO> recentActivities;
    
    // Top Products
    private List<TopProductDTO> topProducts;
    
    // Charts Data
    private ChartsData chartsData;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SummaryStats {
        private BigDecimal totalRevenue;
        private BigDecimal revenueGrowth;
        private int totalOrders;
        private double ordersGrowth;
        private int totalCustomers;
        private double customersGrowth;
        private int totalProducts;
        private int lowStockCount;
        private int outOfStockCount;
        private double conversionRate;
        private double averageOrderValue;
        private double averageOrderValueGrowth;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SalesData {
        private BigDecimal todaySales;
        private BigDecimal yesterdaySales;
        private BigDecimal thisWeekSales;
        private BigDecimal lastWeekSales;
        private BigDecimal thisMonthSales;
        private BigDecimal lastMonthSales;
        private BigDecimal thisYearSales;
        private BigDecimal lastYearSales;
        private Map<String, BigDecimal> dailySales;
        private Map<String, BigDecimal> monthlySales;
        private Map<String, BigDecimal> yearlySales;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class InventoryData {
        private int totalInventoryItems;
        private int totalInventoryValue;
        private int lowStockItems;
        private int outOfStockItems;
        private int pendingOrders;
        private int reservedInventory;
        private Map<String, Integer> categoryDistribution;
        private List<InventoryAlertDTO> inventoryAlerts;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrderData {
        private int pendingOrders;
        private int processingOrders;
        private int shippedOrders;
        private int deliveredOrders;
        private int cancelledOrders;
        private int refundedOrders;
        private Map<String, Integer> orderStatusDistribution;
        private Map<String, Integer> paymentStatusDistribution;
        private List<RecentOrderDTO> recentOrders;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CustomerData {
        private int newCustomersToday;
        private int newCustomersThisWeek;
        private int newCustomersThisMonth;
        private int activeCustomers;
        private int returningCustomers;
        private double customerRetentionRate;
        private Map<String, Integer> customerAcquisition;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChartsData {
        private List<String> labels;
        private List<Dataset> datasets;
        
        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class Dataset {
            private String label;
            private List<BigDecimal> data;
            private String borderColor;
            private String backgroundColor;
        }
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ActivityDTO {
        private String id;
        private String type;
        private String title;
        private String description;
        private String userId;
        private String userName;
        private LocalDateTime timestamp;
        private String icon;
        private String color;
        private String link;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TopProductDTO {
        private String productId;
        private String productName;
        private String productSku;
        private String productImage;
        private int unitsSold;
        private BigDecimal revenue;
        private BigDecimal profit;
        private int views;
        private double conversionRate;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RecentOrderDTO {
        private String orderId;
        private String orderNumber;
        private String customerName;
        private String customerEmail;
        private BigDecimal total;
        private String status;
        private String paymentStatus;
        private LocalDateTime orderDate;
        private int itemCount;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class InventoryAlertDTO {
        private String productId;
        private String productName;
        private String productSku;
        private String productImage;
        private int currentStock;
        private int threshold;
        private String alertType;
        private LocalDateTime alertDate;
    }
}