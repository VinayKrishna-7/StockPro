package com.stockpro.service;

import com.stockpro.dto.WarehouseDtos.WarehouseDto;
import com.stockpro.dto.WarehouseDtos.WarehouseRequest;
import com.stockpro.entity.User;
import com.stockpro.entity.Warehouse;
import com.stockpro.exception.BusinessValidationException;
import com.stockpro.exception.ResourceNotFoundException;
import com.stockpro.repository.InventoryRepository;
import com.stockpro.repository.UserRepository;
import com.stockpro.repository.WarehouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class WarehouseService {

    private final WarehouseRepository warehouseRepository;
    private final UserRepository userRepository;
    private final InventoryRepository inventoryRepository;

    public List<WarehouseDto> getAllWarehouses() {
        return warehouseRepository.findByActiveTrue().stream().map(this::toDto).toList();
    }

    public WarehouseDto getWarehouse(Long id) {
        Warehouse warehouse = warehouseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + id));
        return toDto(warehouse);
    }

    @Transactional
    @CacheEvict(value = "dashboardSummary", allEntries = true)
    public WarehouseDto createWarehouse(WarehouseRequest request) {
        String code = request.getCode().trim().toUpperCase();
        if (warehouseRepository.existsByCode(code)) {
            throw new BusinessValidationException("Warehouse code already exists: " + code);
        }

        User manager = resolveManager(request.getManagerId());
        Warehouse warehouse = Warehouse.builder()
                .code(code)
                .name(request.getName().trim())
                .location(request.getLocation().trim())
                .capacity(request.getCapacity())
                .manager(manager)
                .active(true)
                .build();

        return toDto(warehouseRepository.save(warehouse));
    }

    @Transactional
    @CacheEvict(value = "dashboardSummary", allEntries = true)
    public WarehouseDto updateWarehouse(Long id, WarehouseRequest request) {
        Warehouse warehouse = warehouseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + id));

        String newCode = request.getCode().trim().toUpperCase();
        if (!warehouse.getCode().equals(newCode) && warehouseRepository.existsByCode(newCode)) {
            throw new BusinessValidationException("Warehouse code already exists: " + newCode);
        }

        warehouse.setCode(newCode);
        warehouse.setName(request.getName().trim());
        warehouse.setLocation(request.getLocation().trim());
        warehouse.setCapacity(request.getCapacity());
        warehouse.setManager(resolveManager(request.getManagerId()));

        return toDto(warehouseRepository.save(warehouse));
    }

    private User resolveManager(Long managerId) {
        if (managerId == null) {
            return null;
        }
        return userRepository.findById(managerId)
                .orElseThrow(() -> new ResourceNotFoundException("Manager user not found: " + managerId));
    }

    private WarehouseDto toDto(Warehouse w) {
        Integer used = inventoryRepository.sumUsedCapacityByWarehouse(w.getId());
        int usedCap = used != null ? used : 0;
        double util = w.getCapacity() > 0 ? Math.min(100.0, (usedCap * 100.0) / w.getCapacity()) : 0.0;

        return WarehouseDto.builder()
                .id(w.getId())
                .code(w.getCode())
                .name(w.getName())
                .location(w.getLocation())
                .capacity(w.getCapacity())
                .usedCapacity(usedCap)
                .utilizationPercent(Math.round(util * 10.0) / 10.0)
                .managerId(w.getManager() != null ? w.getManager().getId() : null)
                .managerName(w.getManager() != null ? w.getManager().getFullName() : "Unassigned")
                .active(w.isActive())
                .build();
    }
}
