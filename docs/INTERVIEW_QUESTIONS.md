# StockPro Java Full Stack & Architecture Interview Questions

1. **Why did you separate `availableQuantity` and `reservedQuantity` in the `inventory` table?**
   - Separating them prevents overselling during pending inter-warehouse transfers or order fulfillment. Stock is reserved when a transfer starts (`PENDING`) and only permanently deducted upon completion (`COMPLETED`), or returned if cancelled.

2. **How do you prevent race conditions when two users perform `stock-out` on the same SKU simultaneously?**
   - The `Inventory` entity uses JPA `@Version` optimistic locking. If two transactions read the same version simultaneously, the first commit increments `version` and the second fails with `OptimisticLockingFailureException` instead of silently overwriting the balance.

3. **Why shouldn't you use `@Data` on JPA `@Entity` classes?**
   - Lombok's `@Data` generates `equals`, `hashCode`, and `toString` over all fields, including lazy `@OneToMany` / `@ManyToOne` associations. This can trigger `LazyInitializationException`, `StackOverflowError` on bidirectional links, or broken `Set` membership when IDs change on persist. Using `@Getter`, `@Setter`, `@NoArgsConstructor`, `@AllArgsConstructor`, `@Builder` avoids this cleanly.

4. **Why use `BigDecimal` instead of `double` for prices and PO totals?**
   - `double` uses binary floating-point representation and cannot accurately represent base-10 decimals like `0.10` or `19.99`, causing rounding drift in financial reports. `BigDecimal` gives exact decimal arithmetic.

5. **How does Redis caching stay consistent when products or inventory change?**
   - Read methods (`ProductService.getProduct`, `ReportService.getDashboardSummary`) use `@Cacheable`, while mutating methods (`createProduct`, `stockIn`, `stockOut`, `receiveOrder`) use `@CacheEvict(allEntries = true)` so stale data is invalidated immediately after a database commit.

6. **Why use Apache Kafka for low-stock and purchase order notifications?**
   - Decoupling alert delivery via Kafka keeps inventory transactions fast and resilient. Producers publish `AlertEventPayload` events without blocking on downstream email/SMS/push consumers, and multiple services can subscribe independently.

7. **How does Spring Security enforce RBAC with JWT in a stateless REST API?**
   - `SecurityConfig` sets `SessionCreationPolicy.STATELESS`, `JwtAuthenticationFilter` parses the `Bearer` token once per request to populate `SecurityContextHolder`, and `@EnableMethodSecurity` evaluates `@PreAuthorize("hasAnyRole(...)")` on controller endpoints.

8. **Why soft-delete products (`active = false`) instead of `DELETE FROM products`?**
   - Products are referenced by historical `stock_movements`, `stock_transfers`, and `purchase_order_items`. Hard-deleting would break foreign-key integrity and corrupt audit reports.
