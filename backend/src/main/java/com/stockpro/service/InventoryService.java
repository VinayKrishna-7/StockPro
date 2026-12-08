package com.stockpro.service;

import com.stockpro.dto.InventoryDtos.*;
import com.stockpro.entity.*;
import com.stockpro.entity.enums.MovementType;
import com.stockpro.entity.enums.NotificationType;
import com.stockpro.exception.BusinessValidationException;
import com.stockpro.exception.InsufficientStockException;
import com.stockpro.exception.ResourceNotFoundException;
import com.stockpro.repository.InventoryRepository;
import com.stockpro.repository.ProductRepository;
import com.stockpro.repository.StockMovementRepository;
import com.stockpro.repository.WarehouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final ProductRepository productRepository;
    private final WarehouseRepository warehouseRepository;
    private final StockMovementRepository stockMovementRepository;
    private final AuthService authService;
    private final NotificationService notificationService;

    public Page<InventoryDto> searchInventory(Long warehouseId, String search, Pageable pageable) {
        String normalizedSearch = (search != null && !search.isBlank()) ? search.trim() : null;
        return inventoryRepository.searchInventory(warehouseId, normalizedSearch, pageable).map(this::toDto);
    }

    public Page<StockMovementDto> getStockHistory(Long warehouseId, Long productId, MovementType type, Pageable pageable) {
        return stockMovementRepository.searchMovements(warehouseId, productId, type, pageable)
                .map(this::toMovementDto);
    }

    public List<InventoryDto> getLowStockItems() {
        return inventoryRepository.findLowStockItems().stream().map(this::toDto).toList();
    }

    @Transactional
    @CacheEvict(value = "dashboardSummary", allEntries = true)
    public InventoryDto stockIn(StockOperationRequest request) {
        return addStock(request.getProductId(), request.getWarehouseId(), request.getQuantity(),
                MovementType.STOCK_IN, request.getReferenceCode(), request.getRemarks());
    }

    @Transactional
    @CacheEvict(value = "dashboardSummary", allEntries = true)
    public InventoryDto stockOut(StockOperationRequest request) {
        Inventory inventory = getOrThrowInventory(request.getProductId(), request.getWarehouseId());
        if (inventory.getAvailableQuantity() < request.getQuantity()) {
            throw new InsufficientStockException("Insufficient available stock. Available: "
                    + inventory.getAvailableQuantity() + ", requested: " + request.getQuantity());
        }

        inventory.setAvailableQuantity(inventory.getAvailableQuantity() - request.getQuantity());
        Inventory saved = inventoryRepository.save(inventory);

        recordMovement(saved.getProduct(), saved.getWarehouse(), MovementType.STOCK_OUT,
                request.getQuantity(), request.getReferenceCode(), request.getRemarks());

        checkAndNotifyLowStock(saved);
        return toDto(saved);
    }

    @Transactional
    @CacheEvict(value = "dashboardSummary", allEntries = true)
    public InventoryDto adjustStock(StockAdjustmentRequest request) {
        Product product = findProduct(request.getProductId());
        Warehouse warehouse = findWarehouse(request.getWarehouseId());

        Inventory inventory = inventoryRepository
                .findByProductIdAndWarehouseId(product.getId(), warehouse.getId())
                .orElseGet(() -> Inventory.builder()
                        .product(product)
                        .warehouse(warehouse)
                        .availableQuantity(0)
                        .reservedQuantity(0)
                        .build());

        int delta = request.getNewAvailableQuantity() - inventory.getAvailableQuantity();
        if (delta > 0) {
            validateWarehouseCapacity(warehouse, delta);
        }

        inventory.setAvailableQuantity(request.getNewAvailableQuantity());
        Inventory saved = inventoryRepository.save(inventory);

        recordMovement(product, warehouse, MovementType.ADJUSTMENT, Math.abs(delta),
                "ADJ", request.getRemarks() != null ? request.getRemarks() : "Manual stock adjustment");

        checkAndNotifyLowStock(saved);
        return toDto(saved);
    }

    @Transactional
    public InventoryDto addStock(Long productId, Long warehouseId, int quantity,
                                 MovementType movementType, String referenceCode, String remarks) {
        Product product = findProduct(productId);
        Warehouse warehouse = findWarehouse(warehouseId);
        validateWarehouseCapacity(warehouse, quantity);

        Inventory inventory = inventoryRepository
                .findByProductIdAndWarehouseId(productId, warehouseId)
                .orElseGet(() -> Inventory.builder()
                        .product(product)
                        .warehouse(warehouse)
                        .availableQuantity(0)
                        .reservedQuantity(0)
                        .build());

        inventory.setAvailableQuantity(inventory.getAvailableQuantity() + quantity);
        Inventory saved = inventoryRepository.save(inventory);

        recordMovement(product, warehouse, movementType, quantity, referenceCode, remarks);
        return toDto(saved);
    }

    @Transactional
    public void reserveStock(Long productId, Long warehouseId, int quantity) {
        Inventory inventory = getOrThrowInventory(productId, warehouseId);
        if (inventory.getAvailableQuantity() < quantity) {
            throw new InsufficientStockException("Insufficient available stock to reserve. Available: "
                    + inventory.getAvailableQuantity() + ", requested: " + quantity);
        }
        inventory.setAvailableQuantity(inventory.getAvailableQuantity() - quantity);
        inventory.setReservedQuantity(inventory.getReservedQuantity() + quantity);
        inventoryRepository.save(inventory);
    }

    @Transactional
    public void releaseReservedStock(Long productId, Long warehouseId, int quantity) {
        Inventory inventory = getOrThrowInventory(productId, warehouseId);
        int releaseQty = Math.min(quantity, inventory.getReservedQuantity());
        inventory.setReservedQuantity(inventory.getReservedQuantity() - releaseQty);
        inventory.setAvailableQuantity(inventory.getAvailableQuantity() + releaseQty);
        inventoryRepository.save(inventory);
    }

    @Transactional
    public void consumeReservedStock(Long productId, Long warehouseId, int quantity, String referenceCode, String remarks) {
        Inventory inventory = getOrThrowInventory(productId, warehouseId);
        if (inventory.getReservedQuantity() < quantity) {
            throw new InsufficientStockException("Insufficient reserved stock to complete transfer");
        }
        inventory.setReservedQuantity(inventory.getReservedQuantity() - quantity);
        Inventory saved = inventoryRepository.save(inventory);
        recordMovement(saved.getProduct(), saved.getWarehouse(), MovementType.TRANSFER_OUT, quantity, referenceCode, remarks);
        checkAndNotifyLowStock(saved);
    }

    public void checkAndNotifyLowStock(Inventory inventory) {
        if (inventory.getAvailableQuantity() <= inventory.getProduct().getMinStockLevel()) {
            String title = "Low Stock Alert: " + inventory.getProduct().getSku();
            String message = String.format("%s in %s has %d units left (min level: %d)",
                    inventory.getProduct().getName(),
                    inventory.getWarehouse().getName(),
                    inventory.getAvailableQuantity(),
                    inventory.getProduct().getMinStockLevel());
            notificationService.sendAlert(NotificationType.LOW_STOCK, title, message,
                    inventory.getWarehouse().getManager());
        }
    }

    private void validateWarehouseCapacity(Warehouse warehouse, int additionalQty) {
        Integer used = inventoryRepository.sumUsedCapacityByWarehouse(warehouse.getId());
        int currentUsed = used != null ? used : 0;
        if (currentUsed + additionalQty > warehouse.getCapacity()) {
            throw new BusinessValidationException("Warehouse capacity exceeded for " + warehouse.getName()
                    + " (capacity: " + warehouse.getCapacity() + ", used: " + currentUsed + ")");
        }
    }

    private void recordMovement(Product product, Warehouse warehouse, MovementType type,
                                int quantity, String referenceCode, String remarks) {
        StockMovement movement = StockMovement.builder()
                .product(product)
                .warehouse(warehouse)
                .movementType(type)
                .quantity(quantity)
                .referenceCode(referenceCode)
                .remarks(remarks)
                .performedBy(authService.getCurrentUser())
                .build();
        stockMovementRepository.save(movement);
    }

    private Inventory getOrThrowInventory(Long productId, Long warehouseId) {
        return inventoryRepository.findByProductIdAndWarehouseId(productId, warehouseId)
                .orElseThrow(() -> new InsufficientStockException("No inventory record found for product "
                        + productId + " in warehouse " + warehouseId));
    }

    private Product findProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + id));
    }

    private Warehouse findWarehouse(Long id) {
        return warehouseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + id));
    }

    public InventoryDto toDto(Inventory i) {
        return InventoryDto.builder()
                .id(i.getId())
                .productId(i.getProduct().getId())
                .productSku(i.getProduct().getSku())
                .productName(i.getProduct().getName())
                .minStockLevel(i.getProduct().getMinStockLevel())
                .warehouseId(i.getWarehouse().getId())
                .warehouseName(i.getWarehouse().getName())
                .availableQuantity(i.getAvailableQuantity())
                .reservedQuantity(i.getReservedQuantity())
                .lowStock(i.getAvailableQuantity() <= i.getProduct().getMinStockLevel())
                .updatedAt(i.getUpdatedAt())
                .build();
    }

    private StockMovementDto toMovementDto(StockMovement m) {
        return StockMovementDto.builder()
                .id(m.getId())
                .productId(m.getProduct().getId())
                .productSku(m.getProduct().getSku())
                .productName(m.getProduct().getName())
                .warehouseId(m.getWarehouse().getId())
                .warehouseName(m.getWarehouse().getName())
                .movementType(m.getMovementType())
                .quantity(m.getQuantity())
                .referenceCode(m.getReferenceCode())
                .remarks(m.getRemarks())
                .performedBy(m.getPerformedBy() != null ? m.getPerformedBy().getFullName() : "System")
                .createdAt(m.getCreatedAt())
                .build();
    }
}
