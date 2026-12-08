package com.stockpro.service;

import com.stockpro.dto.InventoryDtos.InventoryDto;
import com.stockpro.dto.ProcurementDtos.PurchaseOrderDto;
import com.stockpro.dto.ReportDtos.*;
import com.stockpro.entity.Inventory;
import com.stockpro.entity.PurchaseOrder;
import com.stockpro.entity.Warehouse;
import com.stockpro.entity.enums.PurchaseOrderStatus;
import com.stockpro.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final ProductRepository productRepository;
    private final WarehouseRepository warehouseRepository;
    private final InventoryRepository inventoryRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final NotificationRepository notificationRepository;
    private final InventoryService inventoryService;
    private final PurchaseOrderService purchaseOrderService;

    @Cacheable(value = "dashboardSummary")
    public DashboardSummaryDto getDashboardSummary() {
        List<InventoryDto> lowStock = inventoryService.getLowStockItems();
        Long available = inventoryRepository.sumTotalAvailableQuantity();

        return DashboardSummaryDto.builder()
                .totalProducts(productRepository.countByActiveTrue())
                .totalWarehouses(warehouseRepository.countByActiveTrue())
                .totalAvailableInventory(available != null ? available : 0L)
                .lowStockCount(lowStock.size())
                .pendingPurchaseOrders(purchaseOrderRepository.countByStatusIn(
                        List.of(PurchaseOrderStatus.DRAFT, PurchaseOrderStatus.ORDERED, PurchaseOrderStatus.PARTIALLY_RECEIVED)))
                .unreadNotifications(notificationRepository.countByReadFalse())
                .lowStockItems(lowStock)
                .build();
    }

    public List<WarehouseStockReportDto> getWarehouseReports() {
        return warehouseRepository.findByActiveTrue().stream().map(this::buildWarehouseReport).toList();
    }

    public PurchaseReportDto getPurchaseReport() {
        List<PurchaseOrder> allOrders = purchaseOrderRepository.findAll();
        long open = allOrders.stream()
                .filter(po -> po.getStatus() == PurchaseOrderStatus.ORDERED || po.getStatus() == PurchaseOrderStatus.PARTIALLY_RECEIVED)
                .count();
        long received = allOrders.stream()
                .filter(po -> po.getStatus() == PurchaseOrderStatus.RECEIVED)
                .count();
        BigDecimal totalSpend = allOrders.stream()
                .filter(po -> po.getStatus() != PurchaseOrderStatus.CANCELLED)
                .map(PurchaseOrder::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<PurchaseOrderDto> recent = purchaseOrderRepository
                .findAllByOrderByCreatedAtDesc(PageRequest.of(0, 10))
                .map(purchaseOrderService::toDto)
                .getContent();

        return PurchaseReportDto.builder()
                .totalOrders(allOrders.size())
                .openOrders(open)
                .receivedOrders(received)
                .totalSpend(totalSpend)
                .recentOrders(recent)
                .build();
    }

    private WarehouseStockReportDto buildWarehouseReport(Warehouse w) {
        List<Inventory> items = inventoryRepository.findByWarehouseId(w.getId());
        int totalAvail = items.stream().mapToInt(Inventory::getAvailableQuantity).sum();
        int totalRes = items.stream().mapToInt(Inventory::getReservedQuantity).sum();
        BigDecimal value = items.stream()
                .map(i -> i.getProduct().getUnitPrice().multiply(BigDecimal.valueOf(i.getAvailableQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return WarehouseStockReportDto.builder()
                .warehouseId(w.getId())
                .warehouseCode(w.getCode())
                .warehouseName(w.getName())
                .location(w.getLocation())
                .capacity(w.getCapacity())
                .totalAvailableUnits(totalAvail)
                .totalReservedUnits(totalRes)
                .totalInventoryValue(value)
                .distinctSkuCount(items.size())
                .build();
    }
}
