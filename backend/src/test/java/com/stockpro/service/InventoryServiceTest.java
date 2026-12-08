package com.stockpro.service;

import com.stockpro.dto.InventoryDtos.InventoryDto;
import com.stockpro.dto.InventoryDtos.StockOperationRequest;
import com.stockpro.entity.Category;
import com.stockpro.entity.Inventory;
import com.stockpro.entity.Product;
import com.stockpro.entity.Warehouse;
import com.stockpro.entity.enums.NotificationType;
import com.stockpro.exception.BusinessValidationException;
import com.stockpro.exception.InsufficientStockException;
import com.stockpro.repository.InventoryRepository;
import com.stockpro.repository.ProductRepository;
import com.stockpro.repository.StockMovementRepository;
import com.stockpro.repository.WarehouseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock private InventoryRepository inventoryRepository;
    @Mock private ProductRepository productRepository;
    @Mock private WarehouseRepository warehouseRepository;
    @Mock private StockMovementRepository stockMovementRepository;
    @Mock private AuthService authService;
    @Mock private NotificationService notificationService;

    @InjectMocks
    private InventoryService inventoryService;

    private Product product;
    private Warehouse warehouse;

    @BeforeEach
    void setUp() {
        Category cat = Category.builder().id(1L).name("Electronics").build();
        product = Product.builder().id(10L).sku("ELC-01").name("Scanner").category(cat)
                .unitPrice(new BigDecimal("120.00")).minStockLevel(5).build();
        warehouse = Warehouse.builder().id(20L).code("WH-1").name("Main Hub").location("NYC").capacity(100).build();
    }

    @Test
    void stockIn_shouldIncreaseAvailableStockAndSaveMovement() {
        Inventory existing = Inventory.builder().id(1L).product(product).warehouse(warehouse)
                .availableQuantity(10).reservedQuantity(0).build();

        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        when(warehouseRepository.findById(20L)).thenReturn(Optional.of(warehouse));
        when(inventoryRepository.sumUsedCapacityByWarehouse(20L)).thenReturn(10);
        when(inventoryRepository.findByProductIdAndWarehouseId(10L, 20L)).thenReturn(Optional.of(existing));
        when(inventoryRepository.save(any(Inventory.class))).thenAnswer(inv -> inv.getArgument(0));

        InventoryDto result = inventoryService.stockIn(
                StockOperationRequest.builder().productId(10L).warehouseId(20L).quantity(15).referenceCode("IN-1").build()
        );

        assertEquals(25, result.getAvailableQuantity());
        verify(stockMovementRepository, times(1)).save(any());
    }

    @Test
    void stockIn_whenCapacityExceeded_shouldThrowValidationException() {
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        when(warehouseRepository.findById(20L)).thenReturn(Optional.of(warehouse));
        when(inventoryRepository.sumUsedCapacityByWarehouse(20L)).thenReturn(95);

        assertThrows(BusinessValidationException.class, () -> inventoryService.stockIn(
                StockOperationRequest.builder().productId(10L).warehouseId(20L).quantity(10).build()
        ));
    }

    @Test
    void stockOut_whenSufficientStock_shouldDeductAndTriggerLowStockAlert() {
        Inventory existing = Inventory.builder().id(1L).product(product).warehouse(warehouse)
                .availableQuantity(8).reservedQuantity(0).build();

        when(inventoryRepository.findByProductIdAndWarehouseId(10L, 20L)).thenReturn(Optional.of(existing));
        when(inventoryRepository.save(any(Inventory.class))).thenAnswer(inv -> inv.getArgument(0));

        InventoryDto result = inventoryService.stockOut(
                StockOperationRequest.builder().productId(10L).warehouseId(20L).quantity(5).build()
        );

        assertEquals(3, result.getAvailableQuantity());
        assertTrue(result.isLowStock());
        verify(notificationService, times(1)).sendAlert(eq(NotificationType.LOW_STOCK), anyString(), anyString(), any());
    }

    @Test
    void stockOut_whenInsufficientStock_shouldThrowInsufficientStockException() {
        Inventory existing = Inventory.builder().id(1L).product(product).warehouse(warehouse)
                .availableQuantity(2).reservedQuantity(0).build();

        when(inventoryRepository.findByProductIdAndWarehouseId(10L, 20L)).thenReturn(Optional.of(existing));

        assertThrows(InsufficientStockException.class, () -> inventoryService.stockOut(
                StockOperationRequest.builder().productId(10L).warehouseId(20L).quantity(5).build()
        ));
    }
}
