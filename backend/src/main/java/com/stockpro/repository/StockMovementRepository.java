package com.stockpro.repository;

import com.stockpro.entity.StockMovement;
import com.stockpro.entity.enums.MovementType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {
    @Query("""
        SELECT m FROM StockMovement m
        WHERE (:warehouseId IS NULL OR m.warehouse.id = :warehouseId)
          AND (:productId IS NULL OR m.product.id = :productId)
          AND (:type IS NULL OR m.movementType = :type)
        """)
    Page<StockMovement> searchMovements(@Param("warehouseId") Long warehouseId,
                                        @Param("productId") Long productId,
                                        @Param("type") MovementType type,
                                        Pageable pageable);
}
