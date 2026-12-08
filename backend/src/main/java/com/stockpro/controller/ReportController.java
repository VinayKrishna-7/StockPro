package com.stockpro.controller;

import com.stockpro.dto.ReportDtos.*;
import com.stockpro.service.NotificationService;
import com.stockpro.service.ReportService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Dashboard, Reports & Notifications", description = "KPI summaries, warehouse & purchase reports, and low-stock notifications")
public class ReportController {

    private final ReportService reportService;
    private final NotificationService notificationService;

    @GetMapping("/dashboard/summary")
    public ResponseEntity<DashboardSummaryDto> getDashboardSummary() {
        return ResponseEntity.ok(reportService.getDashboardSummary());
    }

    @GetMapping("/reports/warehouses")
    public ResponseEntity<List<WarehouseStockReportDto>> getWarehouseReports() {
        return ResponseEntity.ok(reportService.getWarehouseReports());
    }

    @GetMapping("/reports/purchases")
    public ResponseEntity<PurchaseReportDto> getPurchaseReport() {
        return ResponseEntity.ok(reportService.getPurchaseReport());
    }

    @GetMapping("/notifications")
    public ResponseEntity<List<NotificationDto>> getNotifications() {
        return ResponseEntity.ok(notificationService.getRecentNotifications());
    }

    @PatchMapping("/notifications/{id}/read")
    public ResponseEntity<Void> markRead(@PathVariable Long id) {
        notificationService.markAsRead(id);
        return ResponseEntity.noContent().build();
    }
}
