package com.stockpro.dto;

import com.stockpro.entity.enums.NotificationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class ReportDtos {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DashboardSummaryDto {
        private long totalProducts;
        private long totalWarehouses;
        private long totalAvailableInventory;
        private long lowStockCount;
        private long pendingPurchaseOrders;
        private long unreadNotifications;
        private List<InventoryDtos.InventoryDto> lowStockItems;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class WarehouseStockReportDto {
        private Long warehouseId;
        private String warehouseCode;
        private String warehouseName;
        private String location;
        private Integer capacity;
        private Integer totalAvailableUnits;
        private Integer totalReservedUnits;
        private BigDecimal totalInventoryValue;
        private long distinctSkuCount;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PurchaseReportDto {
        private long totalOrders;
        private long openOrders;
        private long receivedOrders;
        private BigDecimal totalSpend;
        private List<ProcurementDtos.PurchaseOrderDto> recentOrders;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class NotificationDto {
        private Long id;
        private NotificationType type;
        private String title;
        private String message;
        private boolean read;
        private LocalDateTime createdAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AlertEventPayload {
        private String eventType;
        private String title;
        private String message;
        private Long recipientId;
        private LocalDateTime timestamp;
    }
}
