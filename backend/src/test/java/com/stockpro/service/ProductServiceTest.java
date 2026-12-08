package com.stockpro.service;

import com.stockpro.dto.CatalogDtos.ProductDto;
import com.stockpro.dto.CatalogDtos.ProductRequest;
import com.stockpro.entity.Category;
import com.stockpro.entity.Product;
import com.stockpro.exception.BusinessValidationException;
import com.stockpro.repository.CategoryRepository;
import com.stockpro.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock private ProductRepository productRepository;
    @Mock private CategoryRepository categoryRepository;

    @InjectMocks
    private ProductService productService;

    @Test
    void createProduct_whenDuplicateSku_shouldThrowValidationException() {
        when(productRepository.existsBySku("SKU-100")).thenReturn(true);

        ProductRequest req = ProductRequest.builder()
                .sku("sku-100").name("Widget").categoryId(1L)
                .unitPrice(new BigDecimal("19.99")).minStockLevel(5).build();

        assertThrows(BusinessValidationException.class, () -> productService.createProduct(req));
    }

    @Test
    void createProduct_shouldUppercaseSkuAndSave() {
        Category cat = Category.builder().id(1L).name("Hardware").build();
        when(productRepository.existsBySku("SKU-200")).thenReturn(false);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(cat));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            p.setId(50L);
            return p;
        });

        ProductDto dto = productService.createProduct(ProductRequest.builder()
                .sku("sku-200").name("Bolt").categoryId(1L)
                .unitPrice(new BigDecimal("2.50")).minStockLevel(20).build());

        assertEquals("SKU-200", dto.getSku());
        assertEquals("Hardware", dto.getCategoryName());
    }
}
