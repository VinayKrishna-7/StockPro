package com.stockpro.service;

import com.stockpro.dto.ProcurementDtos.PurchaseOrderDto;
import com.stockpro.entity.*;
import com.stockpro.entity.enums.MovementType;
import com.stockpro.entity.enums.PurchaseOrderStatus;
import com.stockpro.repository.ProductRepository;
import com.stockpro.repository.PurchaseOrderRepository;
import com.stockpro.repository.SupplierRepository;
import com.stockpro.repository.WarehouseRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PurchaseOrderServiceTest {

    @Mock private PurchaseOrderRepository purchaseOrderRepository;
    @Mock private SupplierRepository supplierRepository;
    @Mock private WarehouseRepository warehouseRepository;
    @Mock private ProductRepository productRepository;
    @Mock private InventoryService inventoryService;
    @Mock private AuthService authService;
    @Mock private NotificationService notificationService;

    @InjectMocks
    private PurchaseOrderService purchaseOrderService;

    @Test
    void receiveOrder_shouldAddStockAndMarkReceived() {
        Product product = Product.builder().id(1L).sku("ELC-1").name("Scanner").build();
        Warehouse warehouse = Warehouse.builder().id(2L).name("East Hub").build();
        Supplier supplier = Supplier.builder().id(3L).name("TechSource").build();

        PurchaseOrder po = PurchaseOrder.builder()
                .id(10L).orderNumber("PO-100").supplier(supplier).warehouse(warehouse)
                .status(PurchaseOrderStatus.ORDERED).totalAmount(new BigDecimal("1000.00")).build();
        PurchaseOrderItem item = PurchaseOrderItem.builder()
                .id(1L).purchaseOrder(po).product(product).quantity(20).receivedQuantity(0)
                .unitCost(new BigDecimal("50.00")).build();
        po.setItems(List.of(item));

        when(purchaseOrderRepository.findById(10L)).thenReturn(Optional.of(po));
        when(purchaseOrderRepository.save(any(PurchaseOrder.class))).thenAnswer(inv -> inv.getArgument(0));

        PurchaseOrderDto result = purchaseOrderService.receiveOrder(10L);

        assertEquals(PurchaseOrderStatus.RECEIVED, result.getStatus());
        assertEquals(20, result.getItems().get(0).getReceivedQuantity());
        verify(inventoryService).addStock(eq(1L), eq(2L), eq(20), eq(MovementType.PO_RECEIPT), eq("PO-100"), anyString());
    }
}
