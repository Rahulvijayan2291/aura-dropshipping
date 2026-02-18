package com.aura.dropshipping.utils;

public final class Constants {
    
    private Constants() {}
    
    // API Versions
    public static final String API_VERSION = "v2";
    
    // Roles
    public static final String ROLE_ADMIN = "ROLE_ADMIN";
    public static final String ROLE_USER = "ROLE_USER";
    public static final String ROLE_SELLER = "ROLE_SELLER";
    
    // Cache Keys
    public static final String CACHE_PRODUCTS = "products";
    public static final String CACHE_USERS = "users";
    public static final String CACHE_ORDERS = "orders";
    public static final String CACHE_CATEGORIES = "categories";
    
    // Order Status
    public static final String ORDER_PENDING = "PENDING";
    public static final String ORDER_PROCESSING = "PROCESSING";
    public static final String ORDER_SHIPPED = "SHIPPED";
    public static final String ORDER_DELIVERED = "DELIVERED";
    public static final String ORDER_CANCELLED = "CANCELLED";
    
    // Payment Status
    public static final String PAYMENT_PENDING = "PENDING";
    public static final String PAYMENT_PAID = "PAID";
    public static final String PAYMENT_FAILED = "FAILED";
    public static final String PAYMENT_REFUNDED = "REFUNDED";
    
    // Error Messages
    public static final String ERROR_USER_NOT_FOUND = "User not found";
    public static final String ERROR_PRODUCT_NOT_FOUND = "Product not found";
    public static final String ERROR_ORDER_NOT_FOUND = "Order not found";
    public static final String ERROR_INSUFFICIENT_STOCK = "Insufficient stock";
    public static final String ERROR_UNAUTHORIZED = "Unauthorized access";
    
    // Success Messages
    public static final String SUCCESS_ORDER_CREATED = "Order created successfully";
    public static final String SUCCESS_PAYMENT_PROCESSED = "Payment processed successfully";
    public static final String SUCCESS_EMAIL_VERIFIED = "Email verified successfully";
    
    // Default Values
    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int DEFAULT_LOW_STOCK_THRESHOLD = 10;
    public static final int DEFAULT_PROFIT_MARGIN = 30;
    
    // Date Formats
    public static final String DATE_FORMAT = "yyyy-MM-dd";
    public static final String DATETIME_FORMAT = "yyyy-MM-dd HH:mm:ss";
    
    // Regex Patterns
    public static final String EMAIL_PATTERN = "^[A-Za-z0-9+_.-]+@(.+)$";
    public static final String PHONE_PATTERN = "^\\+?[0-9]{10,14}$";
    public static final String PASSWORD_PATTERN = "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%^&+=])(?=\\S+$).{8,}$";
    public static final String SKU_PATTERN = "^[A-Z0-9-]{6,20}$";
}