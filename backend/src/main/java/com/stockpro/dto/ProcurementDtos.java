package com.stockpro.dto;

import com.stockpro.entity.enums.PurchaseOrderStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class ProcurementDtos {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SupplierRequest {
        @NotBlank(message = "Supplier name is required")
        private String name;
        private String contactPerson;
        @NotBlank(message = "Email is required")
        @Email
        private String email;
        private String phone;
        private String address;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SupplierDto {
        private Long id;
        private String name;
        private String contactPerson;
        private String email;
        private String phone;
        private String address;
        private boolean active;
        private LocalDateTime createdAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SupplierProductRequest {
        @NotNull
        private Long productId;
        @NotNull
        @DecimalMin("0.01")
        private BigDecimal supplyPrice;
        @Min(1)
        private Integer leadTimeDays;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SupplierProductDto {
        private Long id;
        private Long supplierId;
        private String supplierName;
        private Long productId;
        private String productSku;
        private String productName;
        private BigDecimal supplyPrice;
        private Integer leadTimeDays;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PurchaseOrderItemRequest {
        @NotNull
        private Long productId;
        @NotNull
        @Min(1)
        private Integer quantity;
        @NotNull
        @DecimalMin("0.01")
        private BigDecimal unitCost;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PurchaseOrderRequest {
        @NotNull
        private Long supplierId;
        @NotNull
        private Long warehouseId;
        private LocalDate expectedDate;
        @NotEmpty
        @Valid
        private List<PurchaseOrderItemRequest> items;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PurchaseOrderItemDto {
        private Long id;
        private Long productId;
        private String productSku;
        private String productName;
        private Integer quantity;
        private Integer receivedQuantity;
        private BigDecimal unitCost;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PurchaseOrderDto {
        private Long id;
        private String orderNumber;
        private Long supplierId;
        private String supplierName;
        private Long warehouseId;
        private String warehouseName;
        private PurchaseOrderStatus status;
        private BigDecimal totalAmount;
        private LocalDate expectedDate;
        private String createdBy;
        private List<PurchaseOrderItemDto> items;
        private LocalDateTime createdAt;
        private LocalDateTime receivedAt;
    }
}
