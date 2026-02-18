package com.aura.dropshipping.services;

import com.aura.dropshipping.models.Order;
import com.aura.dropshipping.models.Product;
import com.aura.dropshipping.repositories.OrderRepository;
import com.aura.dropshipping.repositories.ProductRepository;
import com.aura.dropshipping.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AnalyticsService {
    
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    
    // --- Helper to extract BigDecimal from RevenueResult ---
    private BigDecimal getRevenue(LocalDateTime start, LocalDateTime end) {
        OrderRepository.RevenueResult result = orderRepository.sumTotalAmountByDateRange(start, end);
        return (result != null && result.getTotal() != null) ? result.getTotal() : BigDecimal.ZERO;
    }

    @Cacheable(value = "analytics", key = "'sales_' + #period")
    public Map<String, Object> getSalesAnalytics(String period) {
        log.info("Generating sales analytics for period: {}", period);
        
        LocalDateTime endDate = LocalDateTime.now();
        LocalDateTime startDate = getStartDateForPeriod(period);
        
        Map<String, Object> analytics = new LinkedHashMap<>();
        
        // Summary metrics
        analytics.put("period", period);
        analytics.put("totalRevenue", getRevenue(startDate, endDate));
        analytics.put("totalOrders", orderRepository.countByOrderDateBetween(startDate, endDate));
        analytics.put("averageOrderValue", getAverageOrderValue(startDate, endDate));
        analytics.put("conversionRate", getConversionRate(startDate, endDate));
        
        // Time series data
        analytics.put("revenueOverTime", getRevenueOverTime(startDate, endDate, period));
        analytics.put("ordersOverTime", getOrdersOverTime(startDate, endDate, period));
        
        // Breakdowns
        analytics.put("revenueByCategory", getRevenueByCategory(startDate, endDate));
        analytics.put("ordersByStatus", getOrdersByStatus(startDate, endDate));
        analytics.put("paymentMethods", getPaymentMethodDistribution(startDate, endDate));
        
        // Growth rates
        analytics.put("growthRates", calculateGrowthRates(startDate, period));
        
        return analytics;
    }
    
    public List<Map<String, Object>> getTopProducts(int limit) {
        PageRequest pageRequest = PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "soldCount"));
        List<Product> topProducts = productRepository.findTopBySoldCount(pageRequest);
        
        return topProducts.stream()
            .map(product -> {
                Map<String, Object> data = new HashMap<>();
                data.put("id", product.getId());
                data.put("name", product.getName());
                data.put("sku", product.getSku());
                data.put("soldCount", product.getSoldCount());
                data.put("revenue", product.getSellingPrice()
                    .multiply(BigDecimal.valueOf(product.getSoldCount())));
                data.put("profit", product.getProfit()
                    .multiply(BigDecimal.valueOf(product.getSoldCount())));
                data.put("averageRating", product.getAverageRating());
                data.put("reviewCount", product.getReviewCount());
                data.put("image", product.getImages() != null && !product.getImages().isEmpty() ? 
                    product.getImages().get(0) : null);
                return data;
            })
            .collect(Collectors.toList());
    }
    
    @Cacheable(value = "analytics", key = "'customer_' + #period")
    public Map<String, Object> getCustomerAnalytics(String period) {
        LocalDateTime endDate = LocalDateTime.now();
        LocalDateTime startDate = getStartDateForPeriod(period);
        
        Map<String, Object> analytics = new LinkedHashMap<>();
        
        analytics.put("totalCustomers", userRepository.count());
        analytics.put("newCustomers", userRepository.countByCreatedAtBetween(startDate, endDate));
        analytics.put("activeCustomers", getActiveCustomersCount(startDate, endDate));
        analytics.put("customerRetentionRate", calculateRetentionRate(startDate));
        analytics.put("customerLifetimeValue", calculateCustomerLifetimeValue());
        
        return analytics;
    }
    
    @Cacheable(value = "analytics", key = "'inventory'")
    public Map<String, Object> getInventoryAnalytics() {
        Map<String, Object> analytics = new LinkedHashMap<>();
        
        List<Product> allProducts = productRepository.findAll();
        
        analytics.put("totalProducts", allProducts.size());
        analytics.put("totalInventoryValue", allProducts.stream()
            .mapToInt(p -> p.getQuantity() * p.getCostPrice().intValue())
            .sum());
        analytics.put("lowStockItems", productRepository.findLowStockProducts().size());
        analytics.put("outOfStockItems", productRepository.findOutOfStockProducts().size());
        
        analytics.put("inventoryTurnover", calculateInventoryTurnover());
        
        Map<String, Integer> categoryDistribution = allProducts.stream()
            .filter(p -> p.getCategoryName() != null)
            .collect(Collectors.groupingBy(
                Product::getCategoryName,
                Collectors.summingInt(Product::getQuantity)
            ));
        analytics.put("categoryDistribution", categoryDistribution);
        
        return analytics;
    }
    
    public Map<String, BigDecimal> getRevenueOverTime(LocalDateTime startDate, LocalDateTime endDate, String period) {
        Map<String, BigDecimal> revenueData = new LinkedHashMap<>();
        
        switch (period.toLowerCase()) {
            case "today":
                for (int i = 0; i < 24; i++) {
                    LocalDateTime hourStart = startDate.plusHours(i);
                    LocalDateTime hourEnd = hourStart.plusHours(1);
                    revenueData.put(hourStart.format(DateTimeFormatter.ofPattern("HH:00")), 
                        getRevenue(hourStart, hourEnd));
                }
                break;
                
            case "week":
                for (int i = 6; i >= 0; i--) {
                    LocalDateTime date = endDate.minusDays(i);
                    LocalDateTime dayStart = date.truncatedTo(ChronoUnit.DAYS);
                    LocalDateTime dayEnd = dayStart.plusDays(1);
                    revenueData.put(dayStart.format(DateTimeFormatter.ofPattern("EEE")), 
                        getRevenue(dayStart, dayEnd));
                }
                break;
                
            case "month":
                YearMonth yearMonth = YearMonth.from(startDate);
                int daysInMonth = yearMonth.lengthOfMonth();
                for (int i = 1; i <= daysInMonth; i++) {
                    LocalDateTime date = startDate.withDayOfMonth(i);
                    LocalDateTime dayStart = date.truncatedTo(ChronoUnit.DAYS);
                    LocalDateTime dayEnd = dayStart.plusDays(1);
                    revenueData.put(String.valueOf(i), getRevenue(dayStart, dayEnd));
                }
                break;
                
            case "year":
                for (int i = 0; i < 12; i++) {
                    LocalDateTime date = startDate.plusMonths(i);
                    LocalDateTime monthStart = date.withDayOfMonth(1).truncatedTo(ChronoUnit.DAYS);
                    LocalDateTime monthEnd = monthStart.plusMonths(1);
                    revenueData.put(monthStart.format(DateTimeFormatter.ofPattern("MMM")), 
                        getRevenue(monthStart, monthEnd));
                }
                break;
        }
        
        return revenueData;
    }
    
    public Map<String, Long> getOrdersOverTime(LocalDateTime startDate, LocalDateTime endDate, String period) {
        Map<String, Long> ordersData = new LinkedHashMap<>();
        
        switch (period.toLowerCase()) {
            case "week":
                for (int i = 6; i >= 0; i--) {
                    LocalDateTime date = endDate.minusDays(i);
                    LocalDateTime dayStart = date.truncatedTo(ChronoUnit.DAYS);
                    LocalDateTime dayEnd = dayStart.plusDays(1);
                    long count = orderRepository.countByOrderDateBetween(dayStart, dayEnd);
                    ordersData.put(dayStart.format(DateTimeFormatter.ofPattern("EEE")), count);
                }
                break;
                
            case "month":
                for (int i = 1; i <= 4; i++) {
                    LocalDateTime weekStart = startDate.plusWeeks(i - 1);
                    LocalDateTime weekEnd = weekStart.plusWeeks(1);
                    long count = orderRepository.countByOrderDateBetween(weekStart, weekEnd);
                    ordersData.put("Week " + i, count);
                }
                break;
        }
        
        return ordersData;
    }
    
    public Map<String, BigDecimal> getRevenueByCategory(LocalDateTime startDate, LocalDateTime endDate) {
        List<Order> orders = orderRepository.findByOrderDateBetween(startDate, endDate);
        
        List<Product> products = productRepository.findAll();
        Map<String, String> productCategoryMap = products.stream()
                .collect(Collectors.toMap(Product::getId, 
                        p -> p.getCategoryName() != null ? p.getCategoryName() : "Uncategorized"));

        return orders.stream()
            .flatMap(order -> order.getItems().stream())
            .collect(Collectors.groupingBy(
                item -> productCategoryMap.getOrDefault(item.getProductId(), "Uncategorized"),
                Collectors.reducing(BigDecimal.ZERO, 
                    item -> item.getTotalPrice(), 
                    BigDecimal::add)
            ));
    }
    
    public Map<String, Long> getOrdersByStatus(LocalDateTime startDate, LocalDateTime endDate) {
        List<Order> orders = orderRepository.findByOrderDateBetween(startDate, endDate);
        
        return orders.stream()
            .collect(Collectors.groupingBy(
                order -> order.getOrderStatus().toString(),
                Collectors.counting()
            ));
    }
    
    public Map<String, Long> getPaymentMethodDistribution(LocalDateTime startDate, LocalDateTime endDate) {
        List<Order> orders = orderRepository.findByOrderDateBetween(startDate, endDate);
        
        return orders.stream()
            .collect(Collectors.groupingBy(
                Order::getPaymentMethod,
                Collectors.counting()
            ));
    }
    
    public Map<String, Double> calculateGrowthRates(LocalDateTime startDate, String period) {
        Map<String, Double> growthRates = new HashMap<>();
        
        LocalDateTime previousPeriodStart = getPreviousPeriodStartDate(startDate, period);
        LocalDateTime previousPeriodEnd = startDate;
        
        BigDecimal currentRevenue = getRevenue(startDate, LocalDateTime.now());
        BigDecimal previousRevenue = getRevenue(previousPeriodStart, previousPeriodEnd);
        
        long currentOrders = orderRepository.countByOrderDateBetween(startDate, LocalDateTime.now());
        long previousOrders = orderRepository.countByOrderDateBetween(previousPeriodStart, previousPeriodEnd);
        
        int currentCustomers = (int) userRepository.countByCreatedAtBetween(startDate, LocalDateTime.now());
        int previousCustomers = (int) userRepository.countByCreatedAtBetween(previousPeriodStart, previousPeriodEnd);
        
        growthRates.put("revenue", calculateGrowthPercentage(currentRevenue, previousRevenue));
        growthRates.put("orders", calculateGrowthPercentage(currentOrders, previousOrders));
        growthRates.put("customers", calculateGrowthPercentage(currentCustomers, previousCustomers));
        
        return growthRates;
    }
    
    public List<Map<String, Object>> getSalesForecast(int days) {
        List<Map<String, Object>> forecast = new ArrayList<>();
        
        List<BigDecimal> historicalRevenue = getHistoricalRevenue(30);
        BigDecimal movingAverage = calculateMovingAverage(historicalRevenue, 7);
        
        LocalDateTime forecastDate = LocalDateTime.now();
        
        for (int i = 1; i <= days; i++) {
            forecastDate = forecastDate.plusDays(1);
            
            Map<String, Object> dayForecast = new HashMap<>();
            dayForecast.put("date", forecastDate.format(DateTimeFormatter.ISO_LOCAL_DATE));
            dayForecast.put("predictedRevenue", movingAverage
                .multiply(BigDecimal.valueOf(1 + (Math.random() * 0.1 - 0.05))));
            dayForecast.put("predictedOrders", (int) (movingAverage
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP).intValue()));
            dayForecast.put("confidence", 85 + (int) (Math.random() * 10));
            
            forecast.add(dayForecast);
        }
        
        return forecast;
    }
    
    private BigDecimal getAverageOrderValue(LocalDateTime startDate, LocalDateTime endDate) {
        BigDecimal totalRevenue = getRevenue(startDate, endDate);
        long totalOrders = orderRepository.countByOrderDateBetween(startDate, endDate);
        
        return totalOrders > 0 ? 
            totalRevenue.divide(BigDecimal.valueOf(totalOrders), 2, RoundingMode.HALF_UP) : 
            BigDecimal.ZERO;
    }
    
    private double getConversionRate(LocalDateTime startDate, LocalDateTime endDate) {
        long totalOrders = orderRepository.countByOrderDateBetween(startDate, endDate);
        return (totalOrders / 10000.0) * 100;
    }
    
    private long getActiveCustomersCount(LocalDateTime startDate, LocalDateTime endDate) {
        List<String> distinctIds = orderRepository.findDistinctCustomerIdsByOrderDateBetween(startDate, endDate);
        return distinctIds != null ? distinctIds.size() : 0;
    }
    
    private double calculateRetentionRate(LocalDateTime startDate) {
        LocalDateTime thirtyDaysAfter = startDate.plusDays(30);
        
        long customersAtStart = userRepository.countByCreatedAtBefore(startDate);
        Long customersReturned = orderRepository.countDistinctCustomersByOrderDateBetween(
            startDate, thirtyDaysAfter);
        
        long returnedCount = customersReturned != null ? customersReturned : 0;
        
        return customersAtStart > 0 ? 
            (double) returnedCount / customersAtStart * 100 : 0;
    }
    
    private double calculateCustomerLifetimeValue() {
        BigDecimal averageOrderValue = getAverageOrderValue(
            LocalDateTime.now().minusDays(30), LocalDateTime.now());
        double averageOrderFrequency = getAverageOrderFrequency();
        double customerLifespan = 365.0; 
        
        return averageOrderValue.doubleValue() * averageOrderFrequency * (customerLifespan / 30);
    }
    
    private double getAverageOrderFrequency() {
        long totalOrders = orderRepository.count();
        long totalCustomers = userRepository.count();
        
        return totalCustomers > 0 ? (double) totalOrders / totalCustomers : 0;
    }
    
    private double calculateInventoryTurnover() {
        List<Order> orders = orderRepository.findByOrderDateBetween(
            LocalDateTime.now().minusDays(365), LocalDateTime.now());
        
        Map<String, BigDecimal> productCosts = productRepository.findAll().stream()
            .collect(Collectors.toMap(Product::getId, Product::getCostPrice));

        BigDecimal costOfGoodsSold = orders.stream()
            .flatMap(o -> o.getItems().stream())
            .map(item -> {
                BigDecimal cost = productCosts.getOrDefault(item.getProductId(), BigDecimal.ZERO);
                return cost.multiply(BigDecimal.valueOf(item.getQuantity()));
            })
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal averageInventory = getAverageInventory();
        
        return averageInventory.compareTo(BigDecimal.ZERO) > 0 ?
            costOfGoodsSold.divide(averageInventory, 2, RoundingMode.HALF_UP).doubleValue() : 0;
    }
    
    private BigDecimal getAverageInventory() {
        List<Product> products = productRepository.findAll();
        if (products.isEmpty()) return BigDecimal.ZERO;

        return products.stream()
            .map(p -> p.getCostPrice().multiply(BigDecimal.valueOf(p.getQuantity())))
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .divide(BigDecimal.valueOf(products.size()), 2, RoundingMode.HALF_UP);
    }
    
    private List<BigDecimal> getHistoricalRevenue(int days) {
        List<BigDecimal> revenue = new ArrayList<>();
        LocalDateTime endDate = LocalDateTime.now();
        
        for (int i = days; i > 0; i--) {
            LocalDateTime date = endDate.minusDays(i);
            LocalDateTime dayStart = date.truncatedTo(ChronoUnit.DAYS);
            LocalDateTime dayEnd = dayStart.plusDays(1);
            
            revenue.add(getRevenue(dayStart, dayEnd));
        }
        
        return revenue;
    }
    
    private BigDecimal calculateMovingAverage(List<BigDecimal> data, int period) {
        if (data.size() < period) {
            return BigDecimal.ZERO;
        }
        
        List<BigDecimal> lastPeriodData = data.subList(data.size() - period, data.size());
        return lastPeriodData.stream()
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .divide(BigDecimal.valueOf(period), 2, RoundingMode.HALF_UP);
    }
    
    private LocalDateTime getStartDateForPeriod(String period) {
        LocalDateTime now = LocalDateTime.now();
        
        switch (period.toLowerCase()) {
            case "today":
                return now.truncatedTo(ChronoUnit.DAYS);
            case "yesterday":
                return now.minusDays(1).truncatedTo(ChronoUnit.DAYS);
            case "week":
                return now.minusWeeks(1);
            case "month":
                return now.minusMonths(1);
            case "quarter":
                return now.minusMonths(3);
            case "year":
                return now.minusYears(1);
            default:
                return now.minusDays(30);
        }
    }
    
    private LocalDateTime getPreviousPeriodStartDate(LocalDateTime startDate, String period) {
        switch (period.toLowerCase()) {
            case "week":
                return startDate.minusWeeks(1);
            case "month":
                return startDate.minusMonths(1);
            case "quarter":
                return startDate.minusMonths(3);
            case "year":
                return startDate.minusYears(1);
            default:
                return startDate.minusDays(30);
        }
    }
    
    private double calculateGrowthPercentage(Number current, Number previous) {
        if (previous.doubleValue() == 0) {
            return current.doubleValue() > 0 ? 100 : 0;
        }
        return ((current.doubleValue() - previous.doubleValue()) / previous.doubleValue()) * 100;
    }
    
    private double calculateGrowthPercentage(BigDecimal current, BigDecimal previous) {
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
}