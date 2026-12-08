package com.stockpro.dto;

import com.stockpro.entity.enums.TransferStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

public class TransferDtos {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class StockTransferRequest {
        @NotNull(message = "Product ID is required")
        private Long productId;

        @NotNull(message = "Source warehouse ID is required")
        private Long sourceWarehouseId;

        @NotNull(message = "Destination warehouse ID is required")
        private Long destinationWarehouseId;

        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        private Integer quantity;

        private String notes;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class StockTransferDto {
        private Long id;
        private String transferNumber;
        private Long productId;
        private String productSku;
        private String productName;
        private Long sourceWarehouseId;
        private String sourceWarehouseName;
        private Long destinationWarehouseId;
        private String destinationWarehouseName;
        private Integer quantity;
        private TransferStatus status;
        private String notes;
        private String requestedBy;
        private LocalDateTime createdAt;
        private LocalDateTime completedAt;
    }
}
