package com.stockpro.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

public class WarehouseDtos {

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class WarehouseRequest {
        @NotBlank(message = "Warehouse code is required")
        private String code;

        @NotBlank(message = "Warehouse name is required")
        private String name;

        @NotBlank(message = "Location is required")
        private String location;

        @NotNull(message = "Capacity is required")
        @Min(value = 1, message = "Capacity must be at least 1")
        private Integer capacity;

        private Long managerId;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class WarehouseDto {
        private Long id;
        private String code;
        private String name;
        private String location;
        private Integer capacity;
        private Integer usedCapacity;
        private Double utilizationPercent;
        private Long managerId;
        private String managerName;
        private boolean active;
    }
}
