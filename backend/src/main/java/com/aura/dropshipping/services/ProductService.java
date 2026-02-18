package com.aura.dropshipping.services;

import com.aura.dropshipping.dto.request.ProductRequest;
import com.aura.dropshipping.dto.response.ProductResponse;
import com.aura.dropshipping.exceptions.BadRequestException;
import com.aura.dropshipping.exceptions.ResourceNotFoundException;
import com.aura.dropshipping.models.Product;
import com.aura.dropshipping.repositories.ProductRepository;
import com.aura.dropshipping.repositories.ReviewRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductService {

    private final ProductRepository productRepository;
    private final ReviewRepository reviewRepository;
    private final InventoryService inventoryService;
    // Removed undefined CacheService dependency

    private static final int PROFIT_MARGIN = 30;

    @Cacheable(value = "products", key = "#id")
    public ProductResponse getProduct(String id) {
        log.debug("Fetching product with id: {}", id);

        Product product = productRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));

        // Increment view count
        product.setViewCount(product.getViewCount() + 1);
        productRepository.save(product);

        return mapToResponse(product);
    }

    public ProductResponse getProductBySlug(String slug) {
        Product product = productRepository.findBySlug(slug)
            .orElseThrow(() -> new ResourceNotFoundException("Product not found with slug: " + slug));

        return mapToResponse(product);
    }

    public Page<ProductResponse> getAllProducts(Pageable pageable, String category,
                                                String search, Double minPrice, Double maxPrice) {
        Page<Product> products;

        if (search != null && !search.isEmpty()) {
            products = productRepository.searchProducts(search, pageable);
        } else if (category != null && !category.isEmpty()) {
            products = productRepository.findByCategoryIdAndActiveTrue(category, pageable);
        } else {
            products = productRepository.findByActiveTrue(pageable);
        }

        return products.map(this::mapToResponse);
    }

    @CacheEvict(value = "products", allEntries = true)
    @Transactional
    public ProductResponse createProduct(ProductRequest request) {
        log.info("Creating new product: {}", request.getName());

        if (productRepository.findBySku(request.getSku()).isPresent()) {
            throw new BadRequestException("Product with SKU " + request.getSku() + " already exists");
        }

        Product product = Product.builder()
            .sku(request.getSku())
            .slug(generateSlug(request.getName()))
            .name(request.getName())
            .description(request.getDescription())
            .shortDescription(request.getShortDescription())
            .costPrice(request.getCostPrice())
            .sellingPrice(calculateSellingPrice(request.getCostPrice()))
            .compareAtPrice(request.getCompareAtPrice())
            .quantity(request.getQuantity())
            .reservedQuantity(0)
            .lowStockThreshold(request.getLowStockThreshold() != null ?
                request.getLowStockThreshold() : 10)
            .categoryId(request.getCategoryId())
            .categoryName(request.getCategoryName())
            .tags(request.getTags())
            .images(request.getImages())
            .attributes(request.getAttributes())
            .specifications(request.getSpecifications())
            .supplierId(request.getSupplierId())
            .supplierName(request.getSupplierName())
            .supplierSku(request.getSupplierSku())
            .estimatedDeliveryDays(request.getEstimatedDeliveryDays())
            .shippingMethod(request.getShippingMethod())
            .shippingCost(request.getShippingCost())
            .freeShipping(request.isFreeShipping())
            .active(true)
            .featured(false)
            .published(true)
            .publishedAt(LocalDateTime.now())
            .averageRating(0.0)
            .reviewCount(0)
            .soldCount(0)
            .viewCount(0)
            .metaTitle(request.getMetaTitle())
            .metaDescription(request.getMetaDescription())
            .metaKeywords(request.getMetaKeywords())
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .build();

        product.calculateAvailableQuantity();
        product.calculateProfit();

        product = productRepository.save(product);
        log.info("Product created successfully with id: {}", product.getId());

        return mapToResponse(product);
    }

    @CacheEvict(value = "products", key = "#id")
    @Transactional
    public ProductResponse updateProduct(String id, ProductRequest request) {
        log.info("Updating product with id: {}", id);

        Product product = productRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));

        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setShortDescription(request.getShortDescription());
        product.setCostPrice(request.getCostPrice());
        product.setSellingPrice(calculateSellingPrice(request.getCostPrice()));
        product.setCompareAtPrice(request.getCompareAtPrice());
        product.setQuantity(request.getQuantity());
        product.setLowStockThreshold(request.getLowStockThreshold());
        product.setCategoryId(request.getCategoryId());
        product.setCategoryName(request.getCategoryName());
        product.setTags(request.getTags());
        product.setAttributes(request.getAttributes());
        product.setSpecifications(request.getSpecifications());
        product.setSupplierId(request.getSupplierId());
        product.setSupplierName(request.getSupplierName());
        product.setSupplierSku(request.getSupplierSku());
        product.setEstimatedDeliveryDays(request.getEstimatedDeliveryDays());
        product.setShippingMethod(request.getShippingMethod());
        product.setShippingCost(request.getShippingCost());
        product.setFreeShipping(request.isFreeShipping());
        product.setActive(request.isActive());
        product.setFeatured(request.isFeatured());
        product.setMetaTitle(request.getMetaTitle());
        product.setMetaDescription(request.getMetaDescription());
        product.setMetaKeywords(request.getMetaKeywords());
        product.setUpdatedAt(LocalDateTime.now());

        product.calculateAvailableQuantity();
        product.calculateProfit();

        product = productRepository.save(product);
        log.info("Product updated successfully: {}", id);

        return mapToResponse(product);
    }

    @CacheEvict(value = "products", key = "#id")
    @Transactional
    public ProductResponse updateInventory(String id, int quantity) {
        log.info("Updating inventory for product: {}, new quantity: {}", id, quantity);

        Product product = productRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));

        int oldQuantity = product.getQuantity();
        product.setQuantity(quantity);
        product.calculateAvailableQuantity();
        product.setUpdatedAt(LocalDateTime.now());

        product = productRepository.save(product);

        // Log inventory change
        inventoryService.logInventoryChange(
            id,
            oldQuantity,
            quantity,
            quantity - oldQuantity,
            "MANUAL_UPDATE"
        );

        return mapToResponse(product);
    }

    @CacheEvict(value = "products", key = "#id")
    @Transactional
    public void deleteProduct(String id) {
        log.info("Deleting product with id: {}", id);

        Product product = productRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));

        product.setActive(false);
        product.setDeletedAt(LocalDateTime.now());
        productRepository.save(product);

        // Explicit cache eviction is handled by @CacheEvict
        log.info("Product deleted successfully: {}", id);
    }

    public List<ProductResponse> getLowStockProducts() {
        return productRepository.findLowStockProducts()
            .stream()
            .map(this::mapToResponse)
            .collect(Collectors.toList());
    }

    public List<ProductResponse> getFeaturedProducts() {
        return productRepository.findByFeaturedTrueAndActiveTrue()
            .stream()
            .map(this::mapToResponse)
            .collect(Collectors.toList());
    }

    @Transactional
    public ProductResponse uploadImages(String id, List<MultipartFile> files) {
        // Implementation for image upload
        return getProduct(id);
    }

    @Transactional
    public ProductResponse addReview(String productId, int rating, String comment) {
        // Implementation for adding review
        return getProduct(productId);
    }

    private String generateSlug(String name) {
        String slug = name.toLowerCase()
            .replaceAll("[^a-z0-9]+", "-")
            .replaceAll("^-|-$", "");

        // Check uniqueness
        String originalSlug = slug;
        int counter = 1;

        while (productRepository.findBySlug(slug).isPresent()) {
            slug = originalSlug + "-" + counter;
            counter++;
        }

        return slug;
    }

    private BigDecimal calculateSellingPrice(BigDecimal costPrice) {
        if (costPrice == null) {
            return null;
        }

        BigDecimal margin = new BigDecimal(PROFIT_MARGIN)
            .divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP);

        return costPrice
            .multiply(BigDecimal.ONE.add(margin))
            .setScale(2, RoundingMode.HALF_UP);
    }

    private ProductResponse mapToResponse(Product product) {
        return ProductResponse.builder()
            .id(product.getId())
            .sku(product.getSku())
            .slug(product.getSlug())
            .name(product.getName())
            .description(product.getDescription())
            .shortDescription(product.getShortDescription())
            .costPrice(product.getCostPrice())
            .sellingPrice(product.getSellingPrice())
            .compareAtPrice(product.getCompareAtPrice())
            .profit(product.getProfit())
            .profitMargin(product.getProfitMargin())
            .quantity(product.getQuantity())
            .availableQuantity(product.getAvailableQuantity())
            .lowStockThreshold(product.getLowStockThreshold())
            .categoryId(product.getCategoryId())
            .categoryName(product.getCategoryName())
            .tags(product.getTags())
            .images(product.getImages())
            .attributes(product.getAttributes())
            .specifications(product.getSpecifications())
            .supplierId(product.getSupplierId())
            .supplierName(product.getSupplierName())
            .estimatedDeliveryDays(product.getEstimatedDeliveryDays())
            .shippingCost(product.getShippingCost())
            .freeShipping(product.isFreeShipping())
            .active(product.isActive())
            .featured(product.isFeatured())
            .averageRating(product.getAverageRating())
            .reviewCount(product.getReviewCount())
            .soldCount(product.getSoldCount())
            .viewCount(product.getViewCount())
            .metaTitle(product.getMetaTitle())
            .metaDescription(product.getMetaDescription())
            .createdAt(product.getCreatedAt())
            .updatedAt(product.getUpdatedAt())
            .build();
    }
}