package com.stockpro.config;

import com.stockpro.entity.*;
import com.stockpro.entity.enums.*;
import com.stockpro.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final WarehouseRepository warehouseRepository;
    private final InventoryRepository inventoryRepository;
    private final SupplierRepository supplierRepository;

    @Override
    @Transactional
    public void run(String... args) {
        if (roleRepository.count() > 0) {
            return;
        }

        roleRepository.save(Role.builder().name(RoleName.ADMIN).description("System Administrator").build());
        roleRepository.save(Role.builder().name(RoleName.WAREHOUSE_MANAGER).description("Warehouse Manager").build());
        roleRepository.save(Role.builder().name(RoleName.INVENTORY_STAFF).description("Inventory Staff").build());
        roleRepository.save(Role.builder().name(RoleName.PURCHASE_MANAGER).description("Purchase Manager").build());

        Category electronics = categoryRepository.save(Category.builder().name("Electronics").description("Computers, sensors, and networking gear").build());
        Category industrial = categoryRepository.save(Category.builder().name("Industrial Hardware").description("Motors, valves, and safety equipment").build());
        Category packaging = categoryRepository.save(Category.builder().name("Packaging").description("Corrugated boxes, pallets, and tape").build());

        Product laptop = productRepository.save(Product.builder().sku("ELC-1001").name("Enterprise Workstation Laptop").description("16-inch i7 32GB RAM").category(electronics).unitPrice(new BigDecimal("1450.00")).unit("PCS").minStockLevel(10).build());
        Product scanner = productRepository.save(Product.builder().sku("ELC-1002").name("Wireless Barcode Scanner").description("2D industrial RF scanner").category(electronics).unitPrice(new BigDecimal("185.00")).unit("PCS").minStockLevel(15).build());
        Product motor = productRepository.save(Product.builder().sku("IND-2001").name("Brushless Servo Motor 2kW").description("High-torque conveyor motor").category(industrial).unitPrice(new BigDecimal("620.00")).unit("UNIT").minStockLevel(8).build());
        Product helmet = productRepository.save(Product.builder().sku("IND-2002").name("ANSI Safety Helmet").description("Impact-resistant hard hat").category(industrial).unitPrice(new BigDecimal("28.50")).unit("PCS").minStockLevel(25).build());
        Product box = productRepository.save(Product.builder().sku("PKG-3001").name("Heavy Duty Carton 24x18").description("Double-wall shipping box").category(packaging).unitPrice(new BigDecimal("3.20")).unit("PCS").minStockLevel(100).build());

        Warehouse whEast = warehouseRepository.save(Warehouse.builder().code("WH-EAST").name("East Coast Fulfillment Hub").location("Newark, NJ").capacity(5000).build());
        Warehouse whWest = warehouseRepository.save(Warehouse.builder().code("WH-WEST").name("West Coast Logistics Center").location("Oakland, CA").capacity(4000).build());

        inventoryRepository.saveAll(List.of(
                Inventory.builder().product(laptop).warehouse(whEast).availableQuantity(45).reservedQuantity(5).build(),
                Inventory.builder().product(scanner).warehouse(whEast).availableQuantity(12).reservedQuantity(0).build(),
                Inventory.builder().product(motor).warehouse(whEast).availableQuantity(22).reservedQuantity(2).build(),
                Inventory.builder().product(helmet).warehouse(whWest).availableQuantity(18).reservedQuantity(0).build(),
                Inventory.builder().product(box).warehouse(whWest).availableQuantity(650).reservedQuantity(50).build()
        ));

        supplierRepository.save(Supplier.builder().name("TechSource Global").contactPerson("Elena Vance").email("orders@techsource.com").phone("+1-555-0142").address("400 Silicon Ave, San Jose, CA").build());
        supplierRepository.save(Supplier.builder().name("Apex Industrial Supply").contactPerson("David Brooks").email("supply@apexind.com").phone("+1-555-0198").address("82 Foundry Rd, Pittsburgh, PA").build());
    }
}
