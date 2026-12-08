package com.stockpro.dto;

import com.stockpro.entity.enums.MovementType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

public class InventoryDtos {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class StockOperationRequest {
        @NotNull(message = "Product ID is required")
        private Long productId;

        @NotNull(message = "Warehouse ID is required")
        private Long warehouseId;

        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        private Integer quantity;

        private String referenceCode;
        private String remarks;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class StockAdjustmentRequest {
        @NotNull
        private Long productId;
        @NotNull
        private Long warehouseId;
        @NotNull
        @Min(value = 0, message = "Adjusted available quantity cannot be negative")
        private Integer newAvailableQuantity;
        private String remarks;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class InventoryDto {
        private Long id;
        private Long productId;
        private String productSku;
        private String productName;
        private Integer minStockLevel;
        private Long warehouseId;
        private String warehouseName;
        private Integer availableQuantity;
        private Integer reservedQuantity;
        private boolean lowStock;
        private LocalDateTime updatedAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class StockMovementDto {
        private Long id;
        private Long productId;
        private String productSku;
        private String productName;
        private Long warehouseId;
        private String warehouseName;
        private MovementType movementType;
        private Integer quantity;
        private String referenceCode;
        private String remarks;
        private String performedBy;
        private LocalDateTime createdAt;
    }
}
