package com.stockpro.service;

import com.stockpro.dto.ProcurementDtos.*;
import com.stockpro.entity.*;
import com.stockpro.entity.enums.MovementType;
import com.stockpro.entity.enums.NotificationType;
import com.stockpro.entity.enums.PurchaseOrderStatus;
import com.stockpro.exception.BusinessValidationException;
import com.stockpro.exception.ResourceNotFoundException;
import com.stockpro.repository.ProductRepository;
import com.stockpro.repository.PurchaseOrderRepository;
import com.stockpro.repository.SupplierRepository;
import com.stockpro.repository.WarehouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PurchaseOrderService {

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final SupplierRepository supplierRepository;
    private final WarehouseRepository warehouseRepository;
    private final ProductRepository productRepository;
    private final InventoryService inventoryService;
    private final AuthService authService;
    private final NotificationService notificationService;

    public Page<PurchaseOrderDto> getPurchaseOrders(Pageable pageable) {
        return purchaseOrderRepository.findAllByOrderByCreatedAtDesc(pageable).map(this::toDto);
    }

    @Transactional
    @CacheEvict(value = "dashboardSummary", allEntries = true)
    public PurchaseOrderDto createOrder(PurchaseOrderRequest request) {
        Supplier supplier = supplierRepository.findById(request.getSupplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found: " + request.getSupplierId()));
        Warehouse warehouse = warehouseRepository.findById(request.getWarehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found: " + request.getWarehouseId()));

        String orderNumber = "PO-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        PurchaseOrder order = PurchaseOrder.builder()
                .orderNumber(orderNumber)
                .supplier(supplier)
                .warehouse(warehouse)
                .status(PurchaseOrderStatus.ORDERED)
                .expectedDate(request.getExpectedDate())
                .createdBy(authService.getCurrentUser())
                .build();

        BigDecimal total = BigDecimal.ZERO;
        for (PurchaseOrderItemRequest itemReq : request.getItems()) {
            Product product = productRepository.findById(itemReq.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + itemReq.getProductId()));

            PurchaseOrderItem item = PurchaseOrderItem.builder()
                    .purchaseOrder(order)
                    .product(product)
                    .quantity(itemReq.getQuantity())
                    .receivedQuantity(0)
                    .unitCost(itemReq.getUnitCost())
                    .build();
            order.getItems().add(item);

            total = total.add(itemReq.getUnitCost().multiply(BigDecimal.valueOf(itemReq.getQuantity())));
        }
        order.setTotalAmount(total);

        PurchaseOrder saved = purchaseOrderRepository.save(order);
        notificationService.sendAlert(NotificationType.PURCHASE_ORDER,
                "New Purchase Order: " + orderNumber,
                String.format("PO created for %s into %s totaling $%s", supplier.getName(), warehouse.getName(), total),
                warehouse.getManager());

        return toDto(saved);
    }

    @Transactional
    @CacheEvict(value = "dashboardSummary", allEntries = true)
    public PurchaseOrderDto receiveOrder(Long orderId) {
        PurchaseOrder order = purchaseOrderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase order not found: " + orderId));

        if (order.getStatus() == PurchaseOrderStatus.RECEIVED || order.getStatus() == PurchaseOrderStatus.CANCELLED) {
            throw new BusinessValidationException("Purchase order cannot be received from status: " + order.getStatus());
        }

        for (PurchaseOrderItem item : order.getItems()) {
            int remaining = item.getQuantity() - item.getReceivedQuantity();
            if (remaining > 0) {
                inventoryService.addStock(
                        item.getProduct().getId(),
                        order.getWarehouse().getId(),
                        remaining,
                        MovementType.PO_RECEIPT,
                        order.getOrderNumber(),
                        "Received from supplier " + order.getSupplier().getName()
                );
                item.setReceivedQuantity(item.getQuantity());
            }
        }

        order.setStatus(PurchaseOrderStatus.RECEIVED);
        order.setReceivedAt(LocalDateTime.now());
        PurchaseOrder saved = purchaseOrderRepository.save(order);

        notificationService.sendAlert(NotificationType.PURCHASE_ORDER,
                "Purchase Order Received: " + order.getOrderNumber(),
                "All items received into " + order.getWarehouse().getName(),
                order.getWarehouse().getManager());

        return toDto(saved);
    }

    @Transactional
    @CacheEvict(value = "dashboardSummary", allEntries = true)
    public PurchaseOrderDto cancelOrder(Long orderId) {
        PurchaseOrder order = purchaseOrderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase order not found: " + orderId));
        if (order.getStatus() == PurchaseOrderStatus.RECEIVED) {
            throw new BusinessValidationException("Cannot cancel an already received purchase order");
        }
        order.setStatus(PurchaseOrderStatus.CANCELLED);
        return toDto(purchaseOrderRepository.save(order));
    }

    public PurchaseOrderDto toDto(PurchaseOrder po) {
        return PurchaseOrderDto.builder()
                .id(po.getId())
                .orderNumber(po.getOrderNumber())
                .supplierId(po.getSupplier().getId())
                .supplierName(po.getSupplier().getName())
                .warehouseId(po.getWarehouse().getId())
                .warehouseName(po.getWarehouse().getName())
                .status(po.getStatus())
                .totalAmount(po.getTotalAmount())
                .expectedDate(po.getExpectedDate())
                .createdBy(po.getCreatedBy() != null ? po.getCreatedBy().getFullName() : "System")
                .items(po.getItems().stream().map(i -> PurchaseOrderItemDto.builder()
                        .id(i.getId())
                        .productId(i.getProduct().getId())
                        .productSku(i.getProduct().getSku())
                        .productName(i.getProduct().getName())
                        .quantity(i.getQuantity())
                        .receivedQuantity(i.getReceivedQuantity())
                        .unitCost(i.getUnitCost())
                        .build()).toList())
                .createdAt(po.getCreatedAt())
                .receivedAt(po.getReceivedAt())
                .build();
    }
}
