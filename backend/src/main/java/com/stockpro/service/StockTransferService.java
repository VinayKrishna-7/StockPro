package com.stockpro.service;

import com.stockpro.dto.TransferDtos.StockTransferDto;
import com.stockpro.dto.TransferDtos.StockTransferRequest;
import com.stockpro.entity.Product;
import com.stockpro.entity.StockTransfer;
import com.stockpro.entity.Warehouse;
import com.stockpro.entity.enums.MovementType;
import com.stockpro.entity.enums.NotificationType;
import com.stockpro.entity.enums.TransferStatus;
import com.stockpro.exception.BusinessValidationException;
import com.stockpro.exception.ResourceNotFoundException;
import com.stockpro.repository.ProductRepository;
import com.stockpro.repository.StockTransferRepository;
import com.stockpro.repository.WarehouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StockTransferService {

    private final StockTransferRepository transferRepository;
    private final ProductRepository productRepository;
    private final WarehouseRepository warehouseRepository;
    private final InventoryService inventoryService;
    private final AuthService authService;
    private final NotificationService notificationService;

    public Page<StockTransferDto> getTransfers(Pageable pageable) {
        return transferRepository.findAllByOrderByCreatedAtDesc(pageable).map(this::toDto);
    }

    @Transactional
    @CacheEvict(value = "dashboardSummary", allEntries = true)
    public StockTransferDto createTransfer(StockTransferRequest request) {
        if (request.getSourceWarehouseId().equals(request.getDestinationWarehouseId())) {
            throw new BusinessValidationException("Source and destination warehouses must be different");
        }

        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + request.getProductId()));
        Warehouse source = warehouseRepository.findById(request.getSourceWarehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Source warehouse not found: " + request.getSourceWarehouseId()));
        Warehouse destination = warehouseRepository.findById(request.getDestinationWarehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Destination warehouse not found: " + request.getDestinationWarehouseId()));

        inventoryService.reserveStock(product.getId(), source.getId(), request.getQuantity());

        String transferNumber = "TRF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        StockTransfer transfer = StockTransfer.builder()
                .transferNumber(transferNumber)
                .product(product)
                .sourceWarehouse(source)
                .destinationWarehouse(destination)
                .quantity(request.getQuantity())
                .status(TransferStatus.PENDING)
                .notes(request.getNotes())
                .requestedBy(authService.getCurrentUser())
                .build();

        StockTransfer saved = transferRepository.save(transfer);
        notificationService.sendAlert(NotificationType.STOCK_TRANSFER,
                "Transfer Initiated: " + transferNumber,
                String.format("%d units of %s queued from %s to %s",
                        saved.getQuantity(), product.getName(), source.getName(), destination.getName()),
                destination.getManager());
        return toDto(saved);
    }

    @Transactional
    @CacheEvict(value = "dashboardSummary", allEntries = true)
    public StockTransferDto completeTransfer(Long id) {
        StockTransfer transfer = transferRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Stock transfer not found: " + id));

        if (transfer.getStatus() != TransferStatus.PENDING && transfer.getStatus() != TransferStatus.IN_TRANSIT) {
            throw new BusinessValidationException("Transfer cannot be completed from status: " + transfer.getStatus());
        }

        inventoryService.consumeReservedStock(
                transfer.getProduct().getId(),
                transfer.getSourceWarehouse().getId(),
                transfer.getQuantity(),
                transfer.getTransferNumber(),
                "Transferred to " + transfer.getDestinationWarehouse().getName()
        );

        inventoryService.addStock(
                transfer.getProduct().getId(),
                transfer.getDestinationWarehouse().getId(),
                transfer.getQuantity(),
                MovementType.TRANSFER_IN,
                transfer.getTransferNumber(),
                "Received from " + transfer.getSourceWarehouse().getName()
        );

        transfer.setStatus(TransferStatus.COMPLETED);
        transfer.setCompletedAt(LocalDateTime.now());
        return toDto(transferRepository.save(transfer));
    }

    @Transactional
    @CacheEvict(value = "dashboardSummary", allEntries = true)
    public StockTransferDto cancelTransfer(Long id) {
        StockTransfer transfer = transferRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Stock transfer not found: " + id));

        if (transfer.getStatus() != TransferStatus.PENDING) {
            throw new BusinessValidationException("Only PENDING transfers can be cancelled");
        }

        inventoryService.releaseReservedStock(
                transfer.getProduct().getId(),
                transfer.getSourceWarehouse().getId(),
                transfer.getQuantity()
        );

        transfer.setStatus(TransferStatus.CANCELLED);
        return toDto(transferRepository.save(transfer));
    }

    private StockTransferDto toDto(StockTransfer t) {
        return StockTransferDto.builder()
                .id(t.getId())
                .transferNumber(t.getTransferNumber())
                .productId(t.getProduct().getId())
                .productSku(t.getProduct().getSku())
                .productName(t.getProduct().getName())
                .sourceWarehouseId(t.getSourceWarehouse().getId())
                .sourceWarehouseName(t.getSourceWarehouse().getName())
                .destinationWarehouseId(t.getDestinationWarehouse().getId())
                .destinationWarehouseName(t.getDestinationWarehouse().getName())
                .quantity(t.getQuantity())
                .status(t.getStatus())
                .notes(t.getNotes())
                .requestedBy(t.getRequestedBy() != null ? t.getRequestedBy().getFullName() : "System")
                .createdAt(t.getCreatedAt())
                .completedAt(t.getCompletedAt())
                .build();
    }
}
