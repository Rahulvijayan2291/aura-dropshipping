package com.aura.dropshipping.services;

import com.aura.dropshipping.dto.request.SupplierRequest;
import com.aura.dropshipping.dto.response.SupplierResponse;
import com.aura.dropshipping.exceptions.BadRequestException;
import com.aura.dropshipping.exceptions.ResourceNotFoundException;
import com.aura.dropshipping.models.Product;
import com.aura.dropshipping.models.Supplier;
import com.aura.dropshipping.models.ContactInfo;
import com.aura.dropshipping.models.Address;
import com.aura.dropshipping.repositories.ProductRepository;
import com.aura.dropshipping.repositories.SupplierRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class SupplierService {

    private final SupplierRepository supplierRepository;
    private final ProductRepository productRepository;
    private final EmailService emailService;

    @Cacheable(value = "suppliers", key = "#id")
    public SupplierResponse getSupplier(String id) {
        Supplier supplier = supplierRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Supplier not found with id: " + id));

        return mapToResponse(supplier);
    }

    public Page<SupplierResponse> getAllSuppliers(Pageable pageable) {
        return supplierRepository.findByActiveTrue(pageable)
            .map(this::mapToResponse);
    }

    @CacheEvict(value = "suppliers", allEntries = true)
    @Transactional
    public SupplierResponse createSupplier(SupplierRequest request) {
        log.info("Creating new supplier: {}", request.getName());

        if (supplierRepository.findByName(request.getName()).isPresent()) {
            throw new BadRequestException("Supplier with name " + request.getName() + " already exists");
        }

        // Fix: Map request inner classes to domain model classes
        ContactInfo domainContactInfo = mapRequestContactToDomain(request.getContactInfo());
        Address domainAddress = mapRequestAddressToDomain(request.getAddress());

        Supplier supplier = Supplier.builder()
            .supplierCode(generateSupplierCode())
            .name(request.getName())
            .description(request.getDescription())
            .logo(request.getLogo())
            .website(request.getWebsite())
            .apiEndpoint(request.getApiEndpoint())
            .apiKey(request.getApiKey())
            .apiSecret(request.getApiSecret())
            .apiType(request.getApiType())
            .contactInfo(domainContactInfo) // Fix 4: Passing correct domain type
            .address(domainAddress)         // Fix 3: Passing correct domain type
            .status(Supplier.SupplierStatus.PENDING)
            .categories(request.getCategories())
            .shippingMethods(request.getShippingMethods())
            .shippingRates(request.getShippingRates())
            .averageDeliveryDays(request.getAverageDeliveryDays())
            .minOrderQuantity(request.getMinOrderQuantity())
            .minOrderAmount(request.getMinOrderAmount())
            .commission(request.getCommission())
            .paymentTerms(request.getPaymentTerms())
            .returnPolicy(request.getReturnPolicy())
            .warrantyInfo(request.getWarrantyInfo())
            .active(false)
            .autoSync(request.isAutoSync())
            .syncFrequency(request.getSyncFrequency())
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .build();

        supplier = supplierRepository.save(supplier);

        // emailService.sendNewSupplierNotification(supplier);

        log.info("Supplier created successfully with code: {}", supplier.getSupplierCode());

        return mapToResponse(supplier);
    }

    @CacheEvict(value = "suppliers", key = "#id")
    @Transactional
    public SupplierResponse updateSupplier(String id, SupplierRequest request) {
        Supplier supplier = supplierRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Supplier not found with id: " + id));

        supplier.setName(request.getName());
        supplier.setDescription(request.getDescription());
        supplier.setLogo(request.getLogo());
        supplier.setWebsite(request.getWebsite());
        supplier.setApiEndpoint(request.getApiEndpoint());
        supplier.setApiKey(request.getApiKey());
        supplier.setApiSecret(request.getApiSecret());
        supplier.setApiType(request.getApiType());
        
        // Fix 3 & 4: Convert Request DTOs to Domain Models before setting
        supplier.setContactInfo(mapRequestContactToDomain(request.getContactInfo()));
        supplier.setAddress(mapRequestAddressToDomain(request.getAddress()));
        
        supplier.setCategories(request.getCategories());
        supplier.setShippingMethods(request.getShippingMethods());
        supplier.setShippingRates(request.getShippingRates());
        supplier.setAverageDeliveryDays(request.getAverageDeliveryDays());
        supplier.setMinOrderQuantity(request.getMinOrderQuantity());
        supplier.setMinOrderAmount(request.getMinOrderAmount());
        supplier.setCommission(request.getCommission());
        supplier.setPaymentTerms(request.getPaymentTerms());
        supplier.setReturnPolicy(request.getReturnPolicy());
        supplier.setWarrantyInfo(request.getWarrantyInfo());
        supplier.setAutoSync(request.isAutoSync());
        supplier.setSyncFrequency(request.getSyncFrequency());
        supplier.setUpdatedAt(LocalDateTime.now());

        supplier = supplierRepository.save(supplier);
        log.info("Supplier updated successfully: {}", supplier.getSupplierCode());

        return mapToResponse(supplier);
    }

    @CacheEvict(value = "suppliers", key = "#id")
    @Transactional
    public SupplierResponse approveSupplier(String id) {
        Supplier supplier = supplierRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Supplier not found with id: " + id));

        supplier.setStatus(Supplier.SupplierStatus.APPROVED);
        supplier.setActive(true);
        supplier.setApprovedAt(LocalDateTime.now());
        supplier.setUpdatedAt(LocalDateTime.now());

        supplier = supplierRepository.save(supplier);

        // emailService.sendSupplierApprovalNotification(supplier);

        log.info("Supplier approved: {}", supplier.getSupplierCode());

        return mapToResponse(supplier);
    }

    @CacheEvict(value = "suppliers", key = "#id")
    @Transactional
    public SupplierResponse rejectSupplier(String id, String reason) {
        Supplier supplier = supplierRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Supplier not found with id: " + id));

        supplier.setStatus(Supplier.SupplierStatus.REJECTED);
        supplier.setActive(false);
        supplier.setUpdatedAt(LocalDateTime.now());

        supplier = supplierRepository.save(supplier);

        // emailService.sendSupplierRejectionNotification(supplier, reason);

        log.info("Supplier rejected: {}", supplier.getSupplierCode());

        return mapToResponse(supplier);
    }

    @CacheEvict(value = "suppliers", key = "#id")
    @Transactional
    public void deleteSupplier(String id) {
        Supplier supplier = supplierRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Supplier not found with id: " + id));

        supplier.setActive(false);
        supplier.setStatus(Supplier.SupplierStatus.INACTIVE);
        supplier.setUpdatedAt(LocalDateTime.now());

        supplierRepository.save(supplier);
        log.info("Supplier deactivated: {}", supplier.getSupplierCode());
    }

    @Async
    @Scheduled(fixedDelay = 3600000) // Run every hour
    @Transactional
    public void syncSupplierInventory() {
        log.info("Starting supplier inventory sync...");

        // Fix 2: Method is now defined in Repository
        List<Supplier> activeSuppliers = supplierRepository.findByActiveTrueAndAutoSyncTrue();

        activeSuppliers.forEach(supplier -> {
            try {
                syncSupplierProducts(supplier.getId());
                supplier.setLastSyncAt(LocalDateTime.now());
                supplier.setNextSyncAt(LocalDateTime.now().plusHours(1));
                supplier.setSyncStatus("SUCCESS");
                supplier.setLastSyncError(null);
                supplierRepository.save(supplier);
            } catch (Exception e) {
                log.error("Failed to sync supplier {}: {}", supplier.getName(), e.getMessage());
                supplier.setSyncStatus("FAILED");
                supplier.setLastSyncError(e.getMessage());
                supplierRepository.save(supplier);
            }
        });

        log.info("Supplier inventory sync completed");
    }

    @Transactional
    public void syncSupplierProducts(String supplierId) {
        Supplier supplier = supplierRepository.findById(supplierId)
            .orElseThrow(() -> new ResourceNotFoundException("Supplier not found"));

        // Placeholder for actual API integration
        log.info("Syncing products for supplier: {}", supplier.getName());

        supplier.setLastSyncAt(LocalDateTime.now());
        supplierRepository.save(supplier);
    }

    public List<SupplierResponse> getTopSuppliers() {
        return supplierRepository.findTopRatedSuppliers(4.0).stream()
            .map(this::mapToResponse)
            .collect(Collectors.toList());
    }

    public Map<String, Object> getSupplierPerformance(String supplierId) {
        Supplier supplier = supplierRepository.findById(supplierId)
            .orElseThrow(() -> new ResourceNotFoundException("Supplier not found with id: " + supplierId));
        List<Product> products = productRepository.findBySupplierId(supplierId);

        return Map.of(
            "supplier", supplier,
            "totalProducts", products.size(),
            "activeProducts", products.stream().filter(Product::isActive).count(),
            "totalSold", products.stream().mapToInt(Product::getSoldCount).sum(),
            "totalRevenue", products.stream()
                .map(p -> p.getSellingPrice().multiply(BigDecimal.valueOf(p.getSoldCount())))
                .reduce(BigDecimal.ZERO, BigDecimal::add),
            "totalProfit", products.stream()
                .map(p -> p.getProfit().multiply(BigDecimal.valueOf(p.getSoldCount())))
                .reduce(BigDecimal.ZERO, BigDecimal::add),
            "averageRating", products.stream()
                .mapToDouble(Product::getAverageRating)
                .average()
                .orElse(0.0)
        );
    }

    // --- Helper Methods for Mapping ---

    private SupplierResponse mapToResponse(Supplier supplier) {
        // Fix 1: Convert Domain Objects to Maps for Response
        Map<String, String> contactMap = new HashMap<>();
        if (supplier.getContactInfo() != null) {
            if (supplier.getContactInfo().getPrimaryContact() != null) contactMap.put("primaryContact", supplier.getContactInfo().getPrimaryContact());
            if (supplier.getContactInfo().getEmail() != null) contactMap.put("email", supplier.getContactInfo().getEmail());
            if (supplier.getContactInfo().getPhone() != null) contactMap.put("phone", supplier.getContactInfo().getPhone());
        }

        Map<String, String> addressMap = new HashMap<>();
        if (supplier.getAddress() != null) {
            if (supplier.getAddress().getStreet() != null) addressMap.put("street", supplier.getAddress().getStreet());
            if (supplier.getAddress().getCity() != null) addressMap.put("city", supplier.getAddress().getCity());
            if (supplier.getAddress().getState() != null) addressMap.put("state", supplier.getAddress().getState());
            if (supplier.getAddress().getCountry() != null) addressMap.put("country", supplier.getAddress().getCountry());
            if (supplier.getAddress().getZipCode() != null) addressMap.put("zipCode", supplier.getAddress().getZipCode());
        }

        return SupplierResponse.builder()
            .id(supplier.getId())
            .supplierCode(supplier.getSupplierCode())
            .name(supplier.getName())
            .description(supplier.getDescription())
            .logo(supplier.getLogo())
            .website(supplier.getWebsite())
            .apiEndpoint(supplier.getApiEndpoint())
            .apiType(supplier.getApiType())
            .contactInfo(contactMap) // Now passing Map<String, String>
            .address(addressMap)     // Now passing Map<String, String>
            .status(supplier.getStatus())
            .categories(supplier.getCategories())
            .totalProducts(supplier.getTotalProducts())
            .activeProducts(supplier.getActiveProducts())
            .shippingMethods(supplier.getShippingMethods())
            .shippingRates(supplier.getShippingRates())
            .averageDeliveryDays(supplier.getAverageDeliveryDays())
            .minOrderQuantity(supplier.getMinOrderQuantity())
            .minOrderAmount(supplier.getMinOrderAmount())
            .commission(supplier.getCommission())
            .paymentTerms(supplier.getPaymentTerms())
            .returnPolicy(supplier.getReturnPolicy())
            .warrantyInfo(supplier.getWarrantyInfo())
            .rating(supplier.getRating())
            .totalOrders(supplier.getTotalOrders())
            .fulfillmentRate(supplier.getFulfillmentRate())
            .active(supplier.isActive())
            .autoSync(supplier.isAutoSync())
            .lastSyncAt(supplier.getLastSyncAt())
            .syncStatus(supplier.getSyncStatus())
            .createdAt(supplier.getCreatedAt())
            .updatedAt(supplier.getUpdatedAt())
            .build();
    }

    private ContactInfo mapRequestContactToDomain(SupplierRequest.ContactInfo requestInfo) {
        if (requestInfo == null) return null;
        return ContactInfo.builder()
            .primaryContact(requestInfo.getPrimaryContact())
            .email(requestInfo.getEmail())
            .phone(requestInfo.getPhone())
            .alternatePhone(requestInfo.getAlternatePhone())
            .supportEmail(requestInfo.getSupportEmail())
            .supportPhone(requestInfo.getSupportPhone())
            .build();
    }

    private Address mapRequestAddressToDomain(SupplierRequest.Address requestAddress) {
        if (requestAddress == null) return null;
        return Address.builder()
            .street(requestAddress.getStreet())
            .street2(requestAddress.getStreet2())
            .city(requestAddress.getCity())
            .state(requestAddress.getState())
            .zipCode(requestAddress.getZipCode())
            .country(requestAddress.getCountry())
            .build();
    }

    private String generateSupplierCode() {
        return "SUP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}