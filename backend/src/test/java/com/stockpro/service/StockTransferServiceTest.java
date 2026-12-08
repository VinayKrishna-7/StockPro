package com.stockpro.service;

import com.stockpro.dto.TransferDtos.StockTransferDto;
import com.stockpro.dto.TransferDtos.StockTransferRequest;
import com.stockpro.entity.Product;
import com.stockpro.entity.StockTransfer;
import com.stockpro.entity.Warehouse;
import com.stockpro.entity.enums.MovementType;
import com.stockpro.entity.enums.TransferStatus;
import com.stockpro.exception.BusinessValidationException;
import com.stockpro.repository.ProductRepository;
import com.stockpro.repository.StockTransferRepository;
import com.stockpro.repository.WarehouseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StockTransferServiceTest {

    @Mock private StockTransferRepository transferRepository;
    @Mock private ProductRepository productRepository;
    @Mock private WarehouseRepository warehouseRepository;
    @Mock private InventoryService inventoryService;
    @Mock private AuthService authService;
    @Mock private NotificationService notificationService;

    @InjectMocks
    private StockTransferService transferService;

    private Product product;
    private Warehouse wh1;
    private Warehouse wh2;

    @BeforeEach
    void setUp() {
        product = Product.builder().id(1L).sku("SKU-1").name("Laptop").build();
        wh1 = Warehouse.builder().id(1L).code("WH-1").name("East").build();
        wh2 = Warehouse.builder().id(2L).code("WH-2").name("West").build();
    }

    @Test
    void createTransfer_whenSameWarehouse_shouldThrowException() {
        StockTransferRequest req = StockTransferRequest.builder()
                .productId(1L).sourceWarehouseId(1L).destinationWarehouseId(1L).quantity(5).build();

        assertThrows(BusinessValidationException.class, () -> transferService.createTransfer(req));
    }

    @Test
    void createTransfer_shouldReserveStockAndReturnPending() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(warehouseRepository.findById(1L)).thenReturn(Optional.of(wh1));
        when(warehouseRepository.findById(2L)).thenReturn(Optional.of(wh2));
        when(transferRepository.save(any(StockTransfer.class))).thenAnswer(inv -> {
            StockTransfer t = inv.getArgument(0);
            t.setId(99L);
            return t;
        });

        StockTransferDto dto = transferService.createTransfer(StockTransferRequest.builder()
                .productId(1L).sourceWarehouseId(1L).destinationWarehouseId(2L).quantity(10).build());

        assertEquals(TransferStatus.PENDING, dto.getStatus());
        verify(inventoryService).reserveStock(1L, 1L, 10);
    }

    @Test
    void completeTransfer_shouldConsumeReservedAndAddDestinationStock() {
        StockTransfer pending = StockTransfer.builder()
                .id(5L).transferNumber("TRF-123").product(product)
                .sourceWarehouse(wh1).destinationWarehouse(wh2)
                .quantity(10).status(TransferStatus.PENDING).build();

        when(transferRepository.findById(5L)).thenReturn(Optional.of(pending));
        when(transferRepository.save(any(StockTransfer.class))).thenAnswer(inv -> inv.getArgument(0));

        StockTransferDto result = transferService.completeTransfer(5L);

        assertEquals(TransferStatus.COMPLETED, result.getStatus());
        verify(inventoryService).consumeReservedStock(eq(1L), eq(1L), eq(10), eq("TRF-123"), anyString());
        verify(inventoryService).addStock(eq(1L), eq(2L), eq(10), eq(MovementType.TRANSFER_IN), eq("TRF-123"), anyString());
    }
}
