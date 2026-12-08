package com.stockpro.repository;

import com.stockpro.entity.Inventory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {
    Optional<Inventory> findByProductIdAndWarehouseId(Long productId, Long warehouseId);
    List<Inventory> findByWarehouseId(Long warehouseId);

    @Query("""
        SELECT i FROM Inventory i
        WHERE (:warehouseId IS NULL OR i.warehouse.id = :warehouseId)
          AND (:search IS NULL OR LOWER(i.product.name) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(i.product.sku) LIKE LOWER(CONCAT('%', :search, '%')))
        """)
    Page<Inventory> searchInventory(@Param("warehouseId") Long warehouseId,
                                    @Param("search") String search,
                                    Pageable pageable);

    @Query("SELECT COALESCE(SUM(i.availableQuantity), 0) FROM Inventory i")
    Long sumTotalAvailableQuantity();

    @Query("SELECT COALESCE(SUM(i.availableQuantity + i.reservedQuantity), 0) FROM Inventory i WHERE i.warehouse.id = :warehouseId")
    Integer sumUsedCapacityByWarehouse(@Param("warehouseId") Long warehouseId);

    @Query("SELECT i FROM Inventory i WHERE i.availableQuantity <= i.product.minStockLevel")
    List<Inventory> findLowStockItems();
}
