# StockPro System Architecture & Database Design

## 1. Layered Spring Boot Architecture

StockPro follows a clean 4-layer enterprise architecture:

1. **Presentation / REST Controller Layer (`com.stockpro.controller`)**
   - Handles HTTP requests, `@Valid` payload validation, pagination parameters (`Pageable`), and `@PreAuthorize` role enforcement.
2. **Service / Business Logic Layer (`com.stockpro.service`)**
   - Owns `@Transactional` boundaries, warehouse capacity checks, stock reservation/release invariants, Redis `@Cacheable` / `@CacheEvict`, and Kafka event publishing.
3. **Persistence / Repository Layer (`com.stockpro.repository`)**
   - Spring Data JPA interfaces with derived queries and JPQL `@Query` aggregations for dashboards and search.
4. **Domain / Entity Layer (`com.stockpro.entity`)**
   - Normalized MySQL 8 entities with `@Version` optimistic locking on `Inventory` to prevent lost updates during concurrent stock operations.

## 2. Database ER Diagram (12 Core Tables + Mapping)

```mermaid
erDiagram
    ROLES ||--o{ USERS : assigns
    USERS ||--o{ WAREHOUSES : manages
    CATEGORIES ||--o{ PRODUCTS : groups
    PRODUCTS ||--o{ INVENTORY : stocked_as
    WAREHOUSES ||--o{ INVENTORY : stores
    PRODUCTS ||--o{ STOCK_MOVEMENTS : tracks
    WAREHOUSES ||--o{ STOCK_MOVEMENTS : occurs_at
    USERS ||--o{ STOCK_MOVEMENTS : performed_by
    PRODUCTS ||--o{ STOCK_TRANSFERS : moves
    WAREHOUSES ||--o{ STOCK_TRANSFERS : source_dest
    SUPPLIERS ||--o{ SUPPLIER_PRODUCTS : supplies
    PRODUCTS ||--o{ SUPPLIER_PRODUCTS : supplied_by
    SUPPLIERS ||--o{ PURCHASE_ORDERS : fulfills
    WAREHOUSES ||--o{ PURCHASE_ORDERS : receives
    PURCHASE_ORDERS ||--|{ PURCHASE_ORDER_ITEMS : contains
    PRODUCTS ||--o{ PURCHASE_ORDER_ITEMS : ordered_in
    USERS ||--o{ NOTIFICATIONS : receives
```

## 3. Caching, Events, and Scheduling

- **Redis Cache (`RedisConfig`)**: Caches product lookups (`products`), category lists (`categories`), and dashboard KPIs (`dashboardSummary`). Write operations automatically invalidate stale keys via `@CacheEvict`.
- **Apache Kafka (`NotificationService`)**: Publishes `AlertEventPayload` messages to `stockpro.low-stock-alerts` asynchronously. A `@KafkaListener` consumes events and persists `Notification` rows for the UI. In `local` profile (H2), `stockpro.kafka.enabled=false` cleanly bypasses Kafka without crashing startup.
- **Scheduled Job (`LowStockScheduler`)**: Runs every 15 minutes (`@Scheduled(fixedDelay = 900_000)`) to scan `availableQuantity <= minStockLevel` and notify warehouse managers.
