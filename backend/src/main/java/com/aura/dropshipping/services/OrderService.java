package com.aura.dropshipping.services;

import com.aura.dropshipping.dto.request.OrderRequest;
import com.aura.dropshipping.dto.response.OrderResponse;
import com.aura.dropshipping.exceptions.BadRequestException;
import com.aura.dropshipping.exceptions.ResourceNotFoundException;
import com.aura.dropshipping.models.Address;
import com.aura.dropshipping.models.Order;
import com.aura.dropshipping.models.OrderItem;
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
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final InventoryService inventoryService;
    private final EmailService emailService;
    private final SimpMessagingTemplate messagingTemplate;

    @Transactional
    public OrderResponse createOrder(OrderRequest request, String userEmail) {
        log.info("Creating new order for user: {}", userEmail);

        User user = userRepository.findByEmail(userEmail)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        // Validate items and check inventory
        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;

        for (OrderRequest.OrderItemRequest itemRequest : request.getItems()) {
            Product product = productRepository.findById(itemRequest.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + itemRequest.getProductId()));

            // Check inventory
            if (!inventoryService.checkAvailability(product.getId(), itemRequest.getQuantity())) {
                throw new BadRequestException("Product " + product.getName() + " is out of stock");
            }

            // Reserve inventory
            inventoryService.reserveInventory(product.getId(), itemRequest.getQuantity());

            OrderItem orderItem = OrderItem.builder()
                .productId(product.getId())
                .name(product.getName())
                .sku(product.getSku())
                .image(product.getImages() != null && !product.getImages().isEmpty() ?
                    product.getImages().get(0) : null)
                .quantity(itemRequest.getQuantity())
                .unitPrice(product.getSellingPrice())
                .totalPrice(product.getSellingPrice().multiply(new BigDecimal(itemRequest.getQuantity())))
                .supplierId(product.getSupplierId())
                .supplierName(product.getSupplierName())
                .supplierSku(product.getSupplierSku())
                .selectedOptions(itemRequest.getSelectedOptions())
                .build();

            orderItems.add(orderItem);
            subtotal = subtotal.add(orderItem.getTotalPrice());
        }

        // Map DTO addresses to Domain addresses
        Address shippingAddress = mapToAddress(request.getShippingAddress());
        Address billingAddress = mapToAddress(request.getBillingAddress());

        // Create order
        Order order = Order.builder()
            .orderNumber(generateOrderNumber())
            .userId(user.getId())
            .userEmail(user.getEmail())
            .userName(user.getFirstName() + " " + user.getLastName())
            .items(orderItems)
            .shippingAddress(shippingAddress)
            .billingAddress(billingAddress)
            .sameAsShipping(request.isSameAsShipping())
            .subtotal(subtotal)
            .discountAmount(request.getDiscountAmount() != null ? request.getDiscountAmount() : BigDecimal.ZERO)
            .discountCode(request.getDiscountCode())
            .taxAmount(request.getTaxAmount())
            .shippingAmount(request.getShippingAmount())
            .totalAmount(subtotal
                .add(request.getTaxAmount())
                .add(request.getShippingAmount())
                .subtract(request.getDiscountAmount() != null ? request.getDiscountAmount() : BigDecimal.ZERO))
            .currency("USD")
            .paymentMethod(request.getPaymentMethod())
            .paymentStatus(Order.PaymentStatus.PENDING)
            .orderStatus(Order.OrderStatus.PENDING)
            .notes(request.getNotes())
            .dropshippingOrder(true)
            .supplierOrders(new ArrayList<>())
            .orderDate(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .build();

        order = orderRepository.save(order);
        log.info("Order created successfully with number: {}", order.getOrderNumber());

        // Send confirmation email
        emailService.sendOrderConfirmation(order);

        // Send real-time notification
        messagingTemplate.convertAndSend("/topic/orders", "New order created: " + order.getOrderNumber());

        return mapToResponse(order);
    }

    // --- Helper Method to Map Address DTO to Model ---
    private Address mapToAddress(OrderRequest.AddressRequest addressRequest) {
        if (addressRequest == null) return null;

        return Address.builder()
            .fullName(addressRequest.getFullName())
            .street(addressRequest.getStreet())
            .street2(addressRequest.getStreet2())
            .city(addressRequest.getCity())
            .state(addressRequest.getState())
            .zipCode(addressRequest.getZipCode())
            .country(addressRequest.getCountry())
            .phone(addressRequest.getPhone())
            .email(addressRequest.getEmail())
            .build();
    }

    @Transactional
    public OrderResponse updateOrderStatus(String orderId, Order.OrderStatus status) {
        log.info("Updating order status: {} to {}", orderId, status);

        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));

        order.setOrderStatus(status);
        order.setUpdatedAt(LocalDateTime.now());

        if (status == Order.OrderStatus.SHIPPED) {
            order.setShippedDate(LocalDateTime.now());
        } else if (status == Order.OrderStatus.DELIVERED) {
            order.setDeliveredDate(LocalDateTime.now());
        } else if (status == Order.OrderStatus.CANCELLED) {
            // Release reserved inventory
            order.getItems().forEach(item ->
                inventoryService.releaseReservedInventory(item.getProductId(), item.getQuantity())
            );
        }

        order = orderRepository.save(order);

        emailService.sendOrderStatusUpdate(order);

        messagingTemplate.convertAndSend("/topic/orders/" + order.getUserId(),
            "Order " + order.getOrderNumber() + " is now " + status);

        return mapToResponse(order);
    }

    @Cacheable(value = "orders", key = "#orderNumber")
    public OrderResponse getOrderByNumber(String orderNumber) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
            .orElseThrow(() -> new ResourceNotFoundException("Order not found with number: " + orderNumber));

        return mapToResponse(order);
    }

    public Page<OrderResponse> getUserOrders(String userId, Pageable pageable) {
        return orderRepository.findByUserId(userId, pageable)
            .map(this::mapToResponse);
    }

    @CacheEvict(value = "orders", key = "#orderId")
    @Transactional
    public OrderResponse cancelOrder(String orderId, String reason) {
        log.info("Cancelling order: {}", orderId);

        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));

        if (order.getOrderStatus() != Order.OrderStatus.PENDING &&
            order.getOrderStatus() != Order.OrderStatus.PROCESSING) {
            throw new BadRequestException("Order cannot be cancelled in current status: " + order.getOrderStatus());
        }

        order.setOrderStatus(Order.OrderStatus.CANCELLED);
        order.setCancellationReason(reason);
        order.setCancelledAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());

        order.getItems().forEach(item ->
            inventoryService.releaseReservedInventory(item.getProductId(), item.getQuantity())
        );

        order = orderRepository.save(order);

        return mapToResponse(order);
    }

    private String generateOrderNumber() {
        String prefix = "ORD";
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmm"));
        String random = UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        return prefix + timestamp + random;
    }

    private OrderResponse mapToResponse(Order order) {
        List<OrderResponse.OrderItemResponse> itemResponses = order.getItems().stream()
            .map(item -> OrderResponse.OrderItemResponse.builder()
                .productId(item.getProductId())
                .name(item.getName())
                .sku(item.getSku())
                .image(item.getImage())
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .totalPrice(item.getTotalPrice())
                .selectedOptions(item.getSelectedOptions())
                .build())
            .collect(Collectors.toList());

        // Map domain addresses to response DTOs
        OrderResponse.AddressResponse shipping = mapAddressToResponse(order.getShippingAddress());
        OrderResponse.AddressResponse billing = mapAddressToResponse(order.getBillingAddress());

        return OrderResponse.builder()
            .id(order.getId())
            .orderNumber(order.getOrderNumber())
            .userId(order.getUserId())
            .userEmail(order.getUserEmail())
            .userName(order.getUserName())
            .items(itemResponses)
            .shippingAddress(shipping)
            .billingAddress(billing)
            .subtotal(order.getSubtotal())
            .discountAmount(order.getDiscountAmount())
            .discountCode(order.getDiscountCode())
            .taxAmount(order.getTaxAmount())
            .shippingAmount(order.getShippingAmount())
            .totalAmount(order.getTotalAmount())
            .currency(order.getCurrency())
            .paymentMethod(order.getPaymentMethod())
            .paymentStatus(order.getPaymentStatus())
            .orderStatus(order.getOrderStatus())
            .trackingNumber(order.getTrackingNumber())
            .carrier(order.getCarrier())
            .shippingMethod(order.getShippingMethod())
            .shippedDate(order.getShippedDate())
            .estimatedDeliveryDate(order.getEstimatedDeliveryDate())
            .deliveredDate(order.getDeliveredDate())
            .notes(order.getNotes())
            .orderDate(order.getOrderDate())
            .build();
    }

    private OrderResponse.AddressResponse mapAddressToResponse(Address address) {
        if (address == null) return null;
        return OrderResponse.AddressResponse.builder()
            .street(address.getStreet())
            .city(address.getCity())
            .state(address.getState())
            .postalCode(address.getZipCode())
            .country(address.getCountry())
            .build();
    }
}