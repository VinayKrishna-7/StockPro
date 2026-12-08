package com.stockpro.scheduler;

import com.stockpro.entity.Inventory;
import com.stockpro.repository.InventoryRepository;
import com.stockpro.service.InventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class LowStockScheduler {

    private final InventoryRepository inventoryRepository;
    private final InventoryService inventoryService;

    /**
     * Runs every 15 minutes to scan inventory records below minimum threshold.
     */
    @Scheduled(fixedDelay = 900_000, initialDelay = 60_000)
    public void scanLowStockInventory() {
        List<Inventory> lowStockItems = inventoryRepository.findLowStockItems();
        if (!lowStockItems.isEmpty()) {
            log.info("LowStockScheduler detected {} low-stock inventory records", lowStockItems.size());
            lowStockItems.forEach(inventoryService::checkAndNotifyLowStock);
        }
    }
}
