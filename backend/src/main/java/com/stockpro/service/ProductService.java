package com.stockpro.service;

import com.stockpro.dto.CatalogDtos.ProductDto;
import com.stockpro.dto.CatalogDtos.ProductRequest;
import com.stockpro.entity.Category;
import com.stockpro.entity.Product;
import com.stockpro.exception.BusinessValidationException;
import com.stockpro.exception.ResourceNotFoundException;
import com.stockpro.repository.CategoryRepository;
import com.stockpro.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    public Page<ProductDto> searchProducts(String search, Long categoryId, Pageable pageable) {
        String normalizedSearch = (search != null && !search.isBlank()) ? search.trim() : null;
        return productRepository.searchProducts(normalizedSearch, categoryId, pageable).map(this::toDto);
    }

    @Cacheable(value = "products", key = "#id")
    public ProductDto getProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + id));
        return toDto(product);
    }

    @Transactional
    @CacheEvict(value = {"products", "dashboardSummary"}, allEntries = true)
    public ProductDto createProduct(ProductRequest request) {
        String sku = request.getSku().trim().toUpperCase();
        if (productRepository.existsBySku(sku)) {
            throw new BusinessValidationException("SKU already exists: " + sku);
        }
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + request.getCategoryId()));

        Product product = Product.builder()
                .sku(sku)
                .name(request.getName().trim())
                .description(request.getDescription())
                .category(category)
                .unitPrice(request.getUnitPrice())
                .unit(request.getUnit() != null && !request.getUnit().isBlank() ? request.getUnit() : "PCS")
                .minStockLevel(request.getMinStockLevel())
                .active(true)
                .build();

        return toDto(productRepository.save(product));
    }

    @Transactional
    @CacheEvict(value = {"products", "dashboardSummary"}, allEntries = true)
    public ProductDto updateProduct(Long id, ProductRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + id));

        String newSku = request.getSku().trim().toUpperCase();
        if (!product.getSku().equals(newSku) && productRepository.existsBySku(newSku)) {
            throw new BusinessValidationException("SKU already exists: " + newSku);
        }

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + request.getCategoryId()));

        product.setSku(newSku);
        product.setName(request.getName().trim());
        product.setDescription(request.getDescription());
        product.setCategory(category);
        product.setUnitPrice(request.getUnitPrice());
        if (request.getUnit() != null && !request.getUnit().isBlank()) {
            product.setUnit(request.getUnit());
        }
        product.setMinStockLevel(request.getMinStockLevel());

        return toDto(productRepository.save(product));
    }

    @Transactional
    @CacheEvict(value = {"products", "dashboardSummary"}, allEntries = true)
    public void deleteProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + id));
        product.setActive(false);
        productRepository.save(product);
    }

    private ProductDto toDto(Product p) {
        return ProductDto.builder()
                .id(p.getId())
                .sku(p.getSku())
                .name(p.getName())
                .description(p.getDescription())
                .categoryId(p.getCategory().getId())
                .categoryName(p.getCategory().getName())
                .unitPrice(p.getUnitPrice())
                .unit(p.getUnit())
                .minStockLevel(p.getMinStockLevel())
                .active(p.isActive())
                .createdAt(p.getCreatedAt())
                .build();
    }
}
