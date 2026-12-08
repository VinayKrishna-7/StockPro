package com.stockpro.repository;

import com.stockpro.entity.PurchaseOrder;
import com.stockpro.entity.enums.PurchaseOrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {
    Page<PurchaseOrder> findAllByOrderByCreatedAtDesc(Pageable pageable);
    long countByStatusIn(List<PurchaseOrderStatus> statuses);
}
