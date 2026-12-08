# StockPro Teaching Guide — Simple Explanations & Line-by-Line Walkthroughs

This guide explains every module in plain language, covering the business scenario, database design, Java concepts, line-by-line code explanations, and key takeaways.

---

## Module 1: Authentication & Role-Based Security (JWT)
- **Business Scenario**: Warehouse staff should be able to scan stock in and out, while only Administrators can delete products or register users, and Purchase Managers handle suppliers/POs.
- **Database Design**: `roles` stores the 4 enum roles (`ADMIN`, `WAREHOUSE_MANAGER`, `INVENTORY_STAFF`, `PURCHASE_MANAGER`). `users` holds a foreign key `role_id` and BCrypt-hashed passwords.
- **Java Concepts**: Spring Security 6 `SecurityFilterChain`, stateless `SessionCreationPolicy.STATELESS`, `OncePerRequestFilter`, `@PreAuthorize`, `BCryptPasswordEncoder`, JJWT `SecretKey`.
- **Line-by-Line Key Code (`JwtAuthenticationFilter.java`)**:
  - `String authHeader = request.getHeader("Authorization");` — Reads the incoming HTTP header.
  - `if (authHeader == null || !authHeader.startsWith("Bearer "))` — Skips JWT parsing for public endpoints like `/api/auth/login`.
  - `String username = jwtService.extractUsername(token);` — Verifies signature using our HMAC-SHA key and extracts `sub` claim.
  - `SecurityContextHolder.getContext().setAuthentication(authToken);` — Attaches the authenticated user and `ROLE_*` authorities for the current request thread only.

---

## Module 2: Product & Category Management (Redis Caching + Pagination)
- **Business Scenario**: Operations teams manage thousands of SKUs, search by SKU/name, and group items into categories.
- **Database Design**: `categories` (1) -> `products` (N). `sku` has a `UNIQUE` index so duplicates are impossible. Soft-delete (`active = false`) preserves historical stock movements and POs.
- **Java Concepts**: `@Cacheable`, `@CacheEvict`, Spring Data `Pageable` & `Page<T>`, JPQL `LIKE` case-insensitive filtering, `BigDecimal` for currency accuracy (never `double`).
- **Line-by-Line Key Code (`ProductService.java`)**:
  - `@Cacheable(value = "products", key = "#id")` — Checks Redis first; only queries MySQL on a cache miss.
  - `@CacheEvict(value = {"products", "dashboardSummary"}, allEntries = true)` — Clears cached product and KPI counts whenever a product is added, updated, or archived.

---

## Module 3: Warehouse & Inventory Management (Optimistic Locking)
- **Business Scenario**: Each warehouse has a physical unit capacity. Stock-in must never overflow capacity, and stock-out must never drop below zero—even when two staff members scan items simultaneously.
- **Database Design**: `inventory` has a composite unique constraint `(product_id, warehouse_id)` plus `@Version` for optimistic locking, `available_quantity`, and `reserved_quantity`. Every change writes an immutable audit row to `stock_movements`.
- **Java Concepts**: `@Transactional` ACID rollback, `@Version` optimistic locking (`OptimisticLockingFailureException` prevents lost updates), custom `InsufficientStockException`.
- **Line-by-Line Key Code (`InventoryService.java`)**:
  - `validateWarehouseCapacity(warehouse, quantity);` — Sums `available + reserved` units in that warehouse and rejects if `used + incoming > capacity`.
  - `if (inventory.getAvailableQuantity() < request.getQuantity())` — Prevents negative inventory before mutating state.
  - `checkAndNotifyLowStock(saved);` — Immediately fires a `LOW_STOCK` alert when stock drops to or below `product.minStockLevel`.

---

## Module 4: Inter-Warehouse Stock Transfers (Reserve-then-Commit Pattern)
- **Business Scenario**: Moving 50 barcode scanners from East Hub to West Hub takes time in transit. While in transit, those 50 units must not be sold at East Hub, nor double-counted at West Hub.
- **Database Design**: `stock_transfers` references `source_warehouse_id`, `destination_warehouse_id`, `product_id`, and `status` (`PENDING`, `COMPLETED`, `CANCELLED`).
- **Java Concepts**: Two-step reservation pattern inside `@Transactional`:
  1. `createTransfer`: Calls `inventoryService.reserveStock(...)` — moves quantity from `availableQuantity` to `reservedQuantity`.
  2. `completeTransfer`: Calls `consumeReservedStock` (`TRANSFER_OUT`) at source and `addStock` (`TRANSFER_IN`) at destination atomically.
  3. `cancelTransfer`: Calls `releaseReservedStock` to return reserved units back to available stock.

---

## Module 5: Supplier & Purchase Order Automation
- **Business Scenario**: When stock runs low, a Purchase Manager orders from a registered supplier. Once goods arrive at the dock, clicking **Receive Stock** automatically increments inventory and records a `PO_RECEIPT` movement.
- **Database Design**: `suppliers`, `supplier_products` (unit supply price + lead time), `purchase_orders`, and `purchase_order_items` (`CascadeType.ALL`).
- **Java Concepts**: Parent-child JPA cascading, `BigDecimal.multiply` for totals, cross-service orchestration (`PurchaseOrderService` -> `InventoryService` + `NotificationService`).

---

## Module 6: Low-Stock Scheduler, Kafka Alerts & Reporting
- **Business Scenario**: Even if nobody checks the dashboard, the system proactively detects low inventory and notifies managers asynchronously.
- **Java Concepts**: `@Scheduled(fixedDelay = 900_000)`, `ObjectProvider<KafkaTemplate<String, Object>>` (graceful optional injection), `@KafkaListener`, JPQL `COALESCE(SUM(...), 0)`.
