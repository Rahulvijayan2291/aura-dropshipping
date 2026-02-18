package com.aura.dropshipping.services;

import com.aura.dropshipping.dto.response.DashboardResponse;
import com.aura.dropshipping.exceptions.ResourceNotFoundException;
import com.aura.dropshipping.models.Order;
import com.aura.dropshipping.models.Product;
import com.aura.dropshipping.models.User;
import com.aura.dropshipping.repositories.OrderRepository;
import com.aura.dropshipping.repositories.ProductRepository;
import com.aura.dropshipping.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminService {
    
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final EmailService emailService;
    
    @Cacheable(value = "dashboard", key = "'admin'")
    public DashboardResponse getDashboardData() {
        log.info("Fetching admin dashboard data");
        
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startOfDay = now.truncatedTo(ChronoUnit.DAYS);
        LocalDateTime startOfWeek = now.minusDays(7);
        LocalDateTime startOfMonth = now.minusDays(30);
        LocalDateTime startOfYear = now.minusDays(365);
        
        return DashboardResponse.builder()
            .summaryStats(getSummaryStats(now, startOfDay, startOfWeek, startOfMonth, startOfYear))
            .salesData(getSalesData(now, startOfDay, startOfWeek, startOfMonth, startOfYear))
            .inventoryData(getInventoryData())
            .orderData(getOrderData())
            .customerData(getCustomerData(startOfDay, startOfWeek, startOfMonth))
            .recentActivities(getRecentActivities())
            .topProducts(getTopProducts())
            .chartsData(getChartsData())
            .build();
    }
    
    // --- Helper to extract BigDecimal from RevenueResult ---
    private BigDecimal getRevenue(LocalDateTime start, LocalDateTime end) {
        OrderRepository.RevenueResult result = orderRepository.sumTotalAmountByDateRange(start, end);
        return (result != null && result.getTotal() != null) ? result.getTotal() : BigDecimal.ZERO;
    }

    private DashboardResponse.SummaryStats getSummaryStats(
            LocalDateTime now, 
            LocalDateTime startOfDay,
            LocalDateTime startOfWeek, 
            LocalDateTime startOfMonth, 
            LocalDateTime startOfYear) {
        
        // Revenue calculations (Using helper method)
        BigDecimal totalRevenue = getRevenue(null, now);
        BigDecimal todayRevenue = getRevenue(startOfDay, now);
        BigDecimal yesterdayRevenue = getRevenue(startOfDay.minusDays(1), startOfDay);
        
        // Order counts
        long totalOrders = orderRepository.count();
        long todayOrders = orderRepository.countByOrderDateBetween(startOfDay, now);
        long yesterdayOrders = orderRepository.countByOrderDateBetween(
            startOfDay.minusDays(1), startOfDay);
        
        // Customer counts
        long totalCustomers = userRepository.count();
        
        // Product counts
        long totalProducts = productRepository.count();
        long lowStockCount = productRepository.findLowStockProducts().size();
        long outOfStockCount = productRepository.findOutOfStockProducts().size();
        
        // Calculate growth rates
        double revenueGrowth = calculateGrowth(todayRevenue, yesterdayRevenue);
        double ordersGrowth = calculateGrowth(todayOrders, yesterdayOrders);
        
        // Average order value
        BigDecimal averageOrderValue = totalOrders > 0 ? 
            totalRevenue.divide(BigDecimal.valueOf(totalOrders), 2, RoundingMode.HALF_UP) : 
            BigDecimal.ZERO;
            
        BigDecimal previousAOV = yesterdayOrders > 0 ?
            yesterdayRevenue.divide(BigDecimal.valueOf(yesterdayOrders), 2, RoundingMode.HALF_UP) :
            BigDecimal.ZERO;
            
        double aovGrowth = calculateGrowth(averageOrderValue, previousAOV);
        
        return DashboardResponse.SummaryStats.builder()
            .totalRevenue(totalRevenue)
            .revenueGrowth(BigDecimal.valueOf(revenueGrowth))
            .totalOrders((int) totalOrders)
            .ordersGrowth(ordersGrowth)
            .totalCustomers((int) totalCustomers)
            .customersGrowth(0.0) 
            .totalProducts((int) totalProducts)
            .lowStockCount((int) lowStockCount)
            .outOfStockCount((int) outOfStockCount)
            .conversionRate(2.5)
            .averageOrderValue(averageOrderValue.doubleValue())
            .averageOrderValueGrowth(aovGrowth)
            .build();
    }
    
    private DashboardResponse.SalesData getSalesData(
            LocalDateTime now,
            LocalDateTime startOfDay,
            LocalDateTime startOfWeek,
            LocalDateTime startOfMonth,
            LocalDateTime startOfYear) {
        
        // Daily sales
        Map<String, BigDecimal> dailySales = new LinkedHashMap<>();
        for (int i = 6; i >= 0; i--) {
            LocalDateTime date = now.minusDays(i);
            LocalDateTime start = date.truncatedTo(ChronoUnit.DAYS);
            LocalDateTime end = start.plusDays(1);
            dailySales.put(date.format(java.time.format.DateTimeFormatter.ISO_LOCAL_DATE), 
                getRevenue(start, end));
        }
        
        // Monthly sales
        Map<String, BigDecimal> monthlySales = new LinkedHashMap<>();
        for (int i = 11; i >= 0; i--) {
            LocalDateTime date = now.minusMonths(i);
            LocalDateTime start = date.withDayOfMonth(1).truncatedTo(ChronoUnit.DAYS);
            LocalDateTime end = start.plusMonths(1);
            monthlySales.put(date.format(java.time.format.DateTimeFormatter.ofPattern("MMM yyyy")), 
                getRevenue(start, end));
        }
        
        return DashboardResponse.SalesData.builder()
            .todaySales(getRevenue(startOfDay, now))
            .yesterdaySales(getRevenue(startOfDay.minusDays(1), startOfDay))
            .thisWeekSales(getRevenue(startOfWeek, now))
            .lastWeekSales(getRevenue(startOfWeek.minusDays(7), startOfWeek))
            .thisMonthSales(getRevenue(startOfMonth, now))
            .lastMonthSales(getRevenue(startOfMonth.minusDays(30), startOfMonth))
            .thisYearSales(getRevenue(startOfYear, now))
            .lastYearSales(getRevenue(startOfYear.minusDays(365), startOfYear))
            .dailySales(dailySales)
            .monthlySales(monthlySales)
            .build();
    }
    
    private DashboardResponse.InventoryData getInventoryData() {
        List<Product> allProducts = productRepository.findAll();
        
        int totalInventoryValue = allProducts.stream()
            .mapToInt(p -> p.getQuantity() * p.getCostPrice().intValue())
            .sum();
        
        Map<String, Integer> categoryDistribution = allProducts.stream()
            .filter(p -> p.getCategoryName() != null)
            .collect(Collectors.groupingBy(
                Product::getCategoryName,
                Collectors.summingInt(Product::getQuantity)
            ));
        
        List<Product> lowStockProducts = productRepository.findLowStockProducts();
        
        List<DashboardResponse.InventoryAlertDTO> inventoryAlerts = lowStockProducts.stream()
            .limit(10)
            .map(p -> DashboardResponse.InventoryAlertDTO.builder()
                .productId(p.getId())
                .productName(p.getName())
                .productSku(p.getSku())
                .productImage(p.getImages() != null && !p.getImages().isEmpty() ? 
                    p.getImages().get(0) : null)
                .currentStock(p.getAvailableQuantity())
                .threshold(p.getLowStockThreshold())
                .alertType(p.getAvailableQuantity() <= 0 ? "OUT_OF_STOCK" : "LOW_STOCK")
                .alertDate(LocalDateTime.now())
                .build())
            .collect(Collectors.toList());
        
        return DashboardResponse.InventoryData.builder()
            .totalInventoryItems(allProducts.stream().mapToInt(Product::getQuantity).sum())
            .totalInventoryValue(totalInventoryValue)
            .lowStockItems(lowStockProducts.size())
            .outOfStockItems((int) allProducts.stream()
                .filter(p -> p.getAvailableQuantity() <= 0).count())
            .pendingOrders((int) orderRepository.countByOrderStatus(Order.OrderStatus.PENDING))
            .reservedInventory(allProducts.stream().mapToInt(Product::getReservedQuantity).sum())
            .categoryDistribution(categoryDistribution)
            .inventoryAlerts(inventoryAlerts)
            .build();
    }
    
    private DashboardResponse.OrderData getOrderData() {
        List<Order> recentOrders = orderRepository.findTop10ByOrderByOrderDateDesc();
        
        List<DashboardResponse.RecentOrderDTO> recentOrderDTOs = recentOrders.stream()
            .map(order -> DashboardResponse.RecentOrderDTO.builder()
                .orderId(order.getId())
                .orderNumber(order.getOrderNumber())
                .customerName(order.getUserName())
                .customerEmail(order.getUserEmail())
                .total(order.getTotalAmount())
                .status(order.getOrderStatus().toString())
                .paymentStatus(order.getPaymentStatus().toString())
                .orderDate(order.getOrderDate())
                .itemCount(order.getItems().size())
                .build())
            .collect(Collectors.toList());
        
        Map<String, Integer> orderStatusDistribution = new LinkedHashMap<>();
        for (Order.OrderStatus status : Order.OrderStatus.values()) {
            orderStatusDistribution.put(status.toString(), 
                (int) orderRepository.countByOrderStatus(status));
        }
        
        Map<String, Integer> paymentStatusDistribution = new LinkedHashMap<>();
        for (Order.PaymentStatus status : Order.PaymentStatus.values()) {
            paymentStatusDistribution.put(status.toString(),
                (int) orderRepository.countByPaymentStatus(status));
        }
        
        return DashboardResponse.OrderData.builder()
            .pendingOrders((int) orderRepository.countByOrderStatus(Order.OrderStatus.PENDING))
            .processingOrders((int) orderRepository.countByOrderStatus(Order.OrderStatus.PROCESSING))
            .shippedOrders((int) orderRepository.countByOrderStatus(Order.OrderStatus.SHIPPED))
            .deliveredOrders((int) orderRepository.countByOrderStatus(Order.OrderStatus.DELIVERED))
            .cancelledOrders((int) orderRepository.countByOrderStatus(Order.OrderStatus.CANCELLED))
            .refundedOrders((int) orderRepository.countByOrderStatus(Order.OrderStatus.REFUNDED))
            .orderStatusDistribution(orderStatusDistribution)
            .paymentStatusDistribution(paymentStatusDistribution)
            .recentOrders(recentOrderDTOs)
            .build();
    }
    
    private DashboardResponse.CustomerData getCustomerData(
            LocalDateTime startOfDay,
            LocalDateTime startOfWeek,
            LocalDateTime startOfMonth) {
        
        long newToday = userRepository.countByCreatedAtBetween(startOfDay, LocalDateTime.now());
        long newThisWeek = userRepository.countByCreatedAtBetween(startOfWeek, LocalDateTime.now());
        long newThisMonth = userRepository.countByCreatedAtBetween(startOfMonth, LocalDateTime.now());
        
        long activeCustomers = userRepository.countByLastLoginAtAfter(LocalDateTime.now().minusDays(30));
        
        Long customersReturned = orderRepository.countDistinctCustomersByOrderDateAfter(
            LocalDateTime.now().minusDays(30));
        long returningCustomers = customersReturned != null ? customersReturned : 0;
        
        Map<String, Integer> customerAcquisition = new HashMap<>();
        customerAcquisition.put("Direct", 45);
        
        return DashboardResponse.CustomerData.builder()
            .newCustomersToday((int) newToday)
            .newCustomersThisWeek((int) newThisWeek)
            .newCustomersThisMonth((int) newThisMonth)
            .activeCustomers((int) activeCustomers)
            .returningCustomers((int) returningCustomers)
            .customerRetentionRate(calculateRetentionRate())
            .customerAcquisition(customerAcquisition)
            .build();
    }
    
    private List<DashboardResponse.ActivityDTO> getRecentActivities() {
        List<DashboardResponse.ActivityDTO> activities = new ArrayList<>();
        
        orderRepository.findTop5ByOrderByOrderDateDesc().forEach(order -> 
            activities.add(DashboardResponse.ActivityDTO.builder()
                .id(order.getId())
                .type("ORDER")
                .title("New Order #" + order.getOrderNumber())
                .description("Order placed by " + order.getUserName())
                .timestamp(order.getOrderDate())
                .icon("shopping-cart")
                .color("green")
                .link("/admin/orders/" + order.getId())
                .build())
        );
        
        userRepository.findTop5ByOrderByCreatedAtDesc().forEach(user -> 
            activities.add(DashboardResponse.ActivityDTO.builder()
                .id(user.getId())
                .type("USER")
                .title("New User Registration")
                .description(user.getFirstName() + " " + user.getLastName())
                .timestamp(user.getCreatedAt())
                .icon("user-plus")
                .color("blue")
                .link("/admin/users/" + user.getId())
                .build())
        );
        
        activities.sort((a, b) -> b.getTimestamp().compareTo(a.getTimestamp()));
        return activities.stream().limit(10).collect(Collectors.toList());
    }
    
    private List<DashboardResponse.TopProductDTO> getTopProducts() {
        return productRepository.findTopBySoldCount(PageRequest.of(0, 10)).stream()
            .map(product -> {
                int soldCount = product.getSoldCount();
                BigDecimal revenue = product.getSellingPrice()
                    .multiply(BigDecimal.valueOf(soldCount));
                BigDecimal profit = product.getProfit()
                    .multiply(BigDecimal.valueOf(soldCount));
                
                return DashboardResponse.TopProductDTO.builder()
                    .productId(product.getId())
                    .productName(product.getName())
                    .productSku(product.getSku())
                    .productImage(product.getImages() != null && !product.getImages().isEmpty() ? 
                        product.getImages().get(0) : null)
                    .unitsSold(soldCount)
                    .revenue(revenue)
                    .profit(profit)
                    .views(product.getViewCount())
                    .conversionRate(soldCount > 0 && product.getViewCount() > 0 ? 
                        (double) soldCount / product.getViewCount() * 100 : 0)
                    .build();
            })
            .collect(Collectors.toList());
    }
    
    private DashboardResponse.ChartsData getChartsData() {
        List<String> labels = new ArrayList<>();
        List<BigDecimal> revenueData = new ArrayList<>();
        List<BigDecimal> ordersData = new ArrayList<>();
        
        for (int i = 6; i >= 0; i--) {
            LocalDateTime date = LocalDateTime.now().minusDays(i);
            labels.add(date.format(java.time.format.DateTimeFormatter.ofPattern("EEE")));
            
            LocalDateTime start = date.truncatedTo(ChronoUnit.DAYS);
            LocalDateTime end = start.plusDays(1);
            
            BigDecimal revenue = getRevenue(start, end);
            revenueData.add(revenue);
            
            long orders = orderRepository.countByOrderDateBetween(start, end);
            ordersData.add(BigDecimal.valueOf(orders));
        }
        
        List<DashboardResponse.ChartsData.Dataset> datasets = Arrays.asList(
            DashboardResponse.ChartsData.Dataset.builder()
                .label("Revenue")
                .data(revenueData)
                .borderColor("rgb(59, 130, 246)")
                .backgroundColor("rgba(59, 130, 246, 0.1)")
                .build(),
            DashboardResponse.ChartsData.Dataset.builder()
                .label("Orders")
                .data(ordersData)
                .borderColor("rgb(16, 185, 129)")
                .backgroundColor("rgba(16, 185, 129, 0.1)")
                .build()
        );
        
        return DashboardResponse.ChartsData.builder()
            .labels(labels)
            .datasets(datasets)
            .build();
    }
    
    public Page<User> getAllUsers(Pageable pageable) {
        return userRepository.findAll(pageable);
    }
    
    public User getUser(String id) {
        return userRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }
    
    @CacheEvict(value = "users", key = "#id")
    @Transactional
    public User updateUserRole(String id, String role) {
        User user = getUser(id);
        List<String> roles = new ArrayList<>(user.getRoles());
        roles.add("ROLE_" + role.toUpperCase());
        user.setRoles(roles);
        return userRepository.save(user);
    }
    
    @CacheEvict(value = "users", key = "#id")
    @Transactional
    public User toggleUserStatus(String id) {
        User user = getUser(id);
        user.setActive(!user.isActive());
        
        if (!user.isActive()) {
            user.setStatus(User.AccountStatus.SUSPENDED);
        } else {
            user.setStatus(User.AccountStatus.ACTIVE);
        }
        
        return userRepository.save(user);
    }
    
    public Page<Order> getAllOrders(Pageable pageable) {
        return orderRepository.findAll(pageable);
    }
    
    public List<Product> getLowStockProducts() {
        return productRepository.findLowStockProducts();
    }
    
    public Map<String, Object> getSystemStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("status", "healthy");
        stats.put("uptime", System.currentTimeMillis());
        stats.put("totalUsers", userRepository.count());
        stats.put("totalProducts", productRepository.count());
        stats.put("totalOrders", orderRepository.count());
        return stats;
    }
    
    @Transactional
    public void sendBulkEmail(String subject, String content, List<String> userIds) {
        List<User> users = userRepository.findAllById(userIds);
        users.forEach(user -> 
            emailService.sendBulkEmail(user.getEmail(), subject, content)
        );
        log.info("Bulk email sent to {} users", users.size());
    }
    
    private double calculateGrowth(Number current, Number previous) {
        if (previous.doubleValue() == 0) {
            return current.doubleValue() > 0 ? 100 : 0;
        }
        return ((current.doubleValue() - previous.doubleValue()) / previous.doubleValue()) * 100;
    }
    
    private double calculateGrowth(BigDecimal current, BigDecimal previous) {
        if (current == null) current = BigDecimal.ZERO;
        if (previous == null) previous = BigDecimal.ZERO;
        
        if (previous.compareTo(BigDecimal.ZERO) == 0) {
            return current.compareTo(BigDecimal.ZERO) > 0 ? 100 : 0;
        }
        return current.subtract(previous)
            .divide(previous, 4, RoundingMode.HALF_UP)
            .multiply(new BigDecimal("100"))
            .doubleValue();
    }
    
    private double calculateRetentionRate() {
        LocalDateTime thirtyDaysAgo = LocalDateTime.now().minusDays(30);
        LocalDateTime sixtyDaysAgo = LocalDateTime.now().minusDays(60);
        
        long customersThirtyDaysAgo = userRepository.countByCreatedAtBefore(thirtyDaysAgo);
        long activeCustomers = userRepository.countByLastLoginAtAfterAndCreatedAtBefore(
            thirtyDaysAgo, sixtyDaysAgo);
        
        return customersThirtyDaysAgo > 0 ? 
            (double) activeCustomers / customersThirtyDaysAgo * 100 : 0;
    }
}