package com.stockpro.config;

import com.stockpro.entity.*;
import com.stockpro.entity.enums.*;
import com.stockpro.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final WarehouseRepository warehouseRepository;
    private final InventoryRepository inventoryRepository;
    private final StockMovementRepository stockMovementRepository;
    private final SupplierRepository supplierRepository;
    private final SupplierProductRepository supplierProductRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final NotificationRepository notificationRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (roleRepository.count() > 0) {
            return;
        }

        Role adminRole = roleRepository.save(Role.builder().name(RoleName.ADMIN).description("System Administrator").build());
        Role managerRole = roleRepository.save(Role.builder().name(RoleName.WAREHOUSE_MANAGER).description("Warehouse Manager").build());
        Role staffRole = roleRepository.save(Role.builder().name(RoleName.INVENTORY_STAFF).description("Inventory Staff").build());
        Role buyerRole = roleRepository.save(Role.builder().name(RoleName.PURCHASE_MANAGER).description("Purchase Manager").build());

        String encodedPwd = passwordEncoder.encode("Password@123");
        User admin = userRepository.save(User.builder().username("admin").email("admin@stockpro.io").password(encodedPwd).fullName("Alex Rivera").role(adminRole).build());
        User manager = userRepository.save(User.builder().username("manager").email("manager@stockpro.io").password(encodedPwd).fullName("Priya Sharma").role(managerRole).build());
        User staff = userRepository.save(User.builder().username("staff").email("staff@stockpro.io").password(encodedPwd).fullName("Jordan Lee").role(staffRole).build());
        User buyer = userRepository.save(User.builder().username("buyer").email("buyer@stockpro.io").password(encodedPwd).fullName("Marcus Chen").role(buyerRole).build());

        Category electronics = categoryRepository.save(Category.builder().name("Electronics").description("Computers, sensors, and networking gear").build());
        Category industrial = categoryRepository.save(Category.builder().name("Industrial Hardware").description("Motors, valves, and safety equipment").build());
        Category packaging = categoryRepository.save(Category.builder().name("Packaging").description("Corrugated boxes, pallets, and tape").build());

        Product laptop = productRepository.save(Product.builder().sku("ELC-1001").name("Enterprise Workstation Laptop").description("16-inch i7 32GB RAM").category(electronics).unitPrice(new BigDecimal("1450.00")).unit("PCS").minStockLevel(10).build());
        Product scanner = productRepository.save(Product.builder().sku("ELC-1002").name("Wireless Barcode Scanner").description("2D industrial RF scanner").category(electronics).unitPrice(new BigDecimal("185.00")).unit("PCS").minStockLevel(15).build());
        Product motor = productRepository.save(Product.builder().sku("IND-2001").name("Brushless Servo Motor 2kW").description("High-torque conveyor motor").category(industrial).unitPrice(new BigDecimal("620.00")).unit("UNIT").minStockLevel(8).build());
        Product helmet = productRepository.save(Product.builder().sku("IND-2002").name("ANSI Safety Helmet").description("Impact-resistant hard hat").category(industrial).unitPrice(new BigDecimal("28.50")).unit("PCS").minStockLevel(25).build());
        Product box = productRepository.save(Product.builder().sku("PKG-3001").name("Heavy Duty Carton 24x18").description("Double-wall shipping box").category(packaging).unitPrice(new BigDecimal("3.20")).unit("PCS").minStockLevel(100).build());

        Warehouse whEast = warehouseRepository.save(Warehouse.builder().code("WH-EAST").name("East Coast Fulfillment Hub").location("Newark, NJ").capacity(5000).manager(manager).build());
        Warehouse whWest = warehouseRepository.save(Warehouse.builder().code("WH-WEST").name("West Coast Logistics Center").location("Oakland, CA").capacity(4000).manager(manager).build());

        List<Inventory> initialStock = List.of(
                Inventory.builder().product(laptop).warehouse(whEast).availableQuantity(45).reservedQuantity(5).build(),
                Inventory.builder().product(scanner).warehouse(whEast).availableQuantity(12).reservedQuantity(0).build(), // low stock
                Inventory.builder().product(motor).warehouse(whEast).availableQuantity(22).reservedQuantity(2).build(),
                Inventory.builder().product(helmet).warehouse(whWest).availableQuantity(18).reservedQuantity(0).build(), // low stock
                Inventory.builder().product(box).warehouse(whWest).availableQuantity(650).reservedQuantity(50).build()
        );
        inventoryRepository.saveAll(initialStock);

        stockMovementRepository.save(StockMovement.builder().product(laptop).warehouse(whEast).movementType(MovementType.STOCK_IN).quantity(50).referenceCode("INIT-01").remarks("Initial opening balance").performedBy(staff).build());
        stockMovementRepository.save(StockMovement.builder().product(box).warehouse(whWest).movementType(MovementType.STOCK_IN).quantity(700).referenceCode("INIT-02").remarks("Initial packaging batch").performedBy(staff).build());

        Supplier techSource = supplierRepository.save(Supplier.builder().name("TechSource Global").contactPerson("Elena Vance").email("orders@techsource.com").phone("+1-555-0142").address("400 Silicon Ave, San Jose, CA").build());
        Supplier apexIndustrial = supplierRepository.save(Supplier.builder().name("Apex Industrial Supply").contactPerson("David Brooks").email("supply@apexind.com").phone("+1-555-0198").address("82 Foundry Rd, Pittsburgh, PA").build());

        supplierProductRepository.save(SupplierProduct.builder().supplier(techSource).product(laptop).supplyPrice(new BigDecimal("1290.00")).leadTimeDays(4).build());
        supplierProductRepository.save(SupplierProduct.builder().supplier(techSource).product(scanner).supplyPrice(new BigDecimal("155.00")).leadTimeDays(3).build());
        supplierProductRepository.save(SupplierProduct.builder().supplier(apexIndustrial).product(motor).supplyPrice(new BigDecimal("540.00")).leadTimeDays(7).build());
        supplierProductRepository.save(SupplierProduct.builder().supplier(apexIndustrial).product(helmet).supplyPrice(new BigDecimal("21.00")).leadTimeDays(2).build());

        PurchaseOrder po = PurchaseOrder.builder()
                .orderNumber("PO-DEMO1001")
                .supplier(techSource)
                .warehouse(whEast)
                .status(PurchaseOrderStatus.ORDERED)
                .expectedDate(LocalDate.now().plusDays(4))
                .totalAmount(new BigDecimal("4650.00"))
                .createdBy(buyer)
                .build();
        po.getItems().add(PurchaseOrderItem.builder().purchaseOrder(po).product(scanner).quantity(30).receivedQuantity(0).unitCost(new BigDecimal("155.00")).build());
        purchaseOrderRepository.save(po);

        notificationRepository.save(Notification.builder()
                .type(NotificationType.LOW_STOCK)
                .title("Low Stock Alert: ELC-1002")
                .message("Wireless Barcode Scanner in East Coast Fulfillment Hub has 12 units left (min level: 15)")
                .recipient(manager)
                .build());
        notificationRepository.save(Notification.builder()
                .type(NotificationType.LOW_STOCK)
                .title("Low Stock Alert: IND-2002")
                .message("ANSI Safety Helmet in West Coast Logistics Center has 18 units left (min level: 25)")
                .recipient(admin)
                .build());
    }
}
