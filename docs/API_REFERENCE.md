# StockPro REST API Reference

Base URL: `http://localhost:8080/api`  
Interactive Swagger UI: `http://localhost:8080/swagger-ui.html`

All endpoints except `/api/auth/login` require header:
`Authorization: Bearer <JWT_TOKEN>`

---

## 1. Authentication

### `POST /api/auth/login`
**Request:**
```json
{
  "username": "admin",
  "password": "Password@123"
}
```
**Response (`200 OK`):**
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "userId": 1,
  "username": "admin",
  "fullName": "Alex Rivera",
  "email": "admin@stockpro.io",
  "role": "ADMIN"
}
```

---

## 2. Products

### `GET /api/products?search=scanner&page=0&size=10`
Returns paginated `Page<ProductDto>`.

### `POST /api/products` (`ADMIN`, `WAREHOUSE_MANAGER`, `PURCHASE_MANAGER`)
**Request:**
```json
{
  "sku": "ELC-1099",
  "name": "Thermal Label Printer",
  "description": "4x6 shipping label printer",
  "categoryId": 1,
  "unitPrice": 249.99,
  "unit": "PCS",
  "minStockLevel": 10
}
```

---

## 3. Inventory Operations

### `POST /api/inventory/stock-in`
**Request:**
```json
{
  "productId": 1,
  "warehouseId": 1,
  "quantity": 25,
  "referenceCode": "GRN-4021",
  "remarks": "Vendor delivery"
}
```

### `POST /api/inventory/stock-out`
**Request:**
```json
{
  "productId": 2,
  "warehouseId": 1,
  "quantity": 5,
  "referenceCode": "SO-9012",
  "remarks": "Customer shipment"
}
```
If stock is insufficient, returns **`400 Bad Request`**:
```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Insufficient available stock. Available: 2, requested: 5",
  "path": "/api/inventory/stock-out"
}
```

---

## 4. Stock Transfers

### `POST /api/transfers`
```json
{
  "productId": 1,
  "sourceWarehouseId": 1,
  "destinationWarehouseId": 2,
  "quantity": 10,
  "notes": "Rebalancing West Coast stock"
}
```
### `POST /api/transfers/{id}/complete`
Atomically deducts reserved stock from source warehouse and adds stock to destination warehouse.

---

## 5. Purchase Orders

### `POST /api/purchase-orders`
```json
{
  "supplierId": 1,
  "warehouseId": 1,
  "expectedDate": "2026-12-15",
  "items": [
    { "productId": 2, "quantity": 30, "unitCost": 155.00 }
  ]
}
```
### `POST /api/purchase-orders/{id}/receive`
Marks PO as `RECEIVED` and automatically increments destination warehouse inventory.

---

## 6. Dashboard & Reports
- `GET /api/dashboard/summary` — Total products, warehouses, available inventory, low-stock count, pending POs.
- `GET /api/reports/warehouses` — Warehouse utilization and stock valuation.
- `GET /api/reports/purchases` — Order counts and total procurement spend.
- `GET /api/notifications` — Recent low-stock and PO alerts.
