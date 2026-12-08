import { useEffect, useState } from 'react';
import { SlidersHorizontal, Search } from 'lucide-react';
import api, { extractError } from '../services/api';
import { useAuth } from '../context/AuthContext';

export default function InventoryPage() {
  const { hasRole } = useAuth();
  const canOperate = hasRole('ADMIN', 'WAREHOUSE_MANAGER', 'INVENTORY_STAFF');

  const [items, setItems] = useState([]);
  const [warehouses, setWarehouses] = useState([]);
  const [warehouseFilter, setWarehouseFilter] = useState('');
  const [search, setSearch] = useState('');
  const [adjustItem, setAdjustItem] = useState(null);
  const [newQty, setNewQty] = useState(0);
  const [remarks, setRemarks] = useState('');
  const [error, setError] = useState('');

  const loadInventory = async () => {
    try {
      const params = { page: 0, size: 50 };
      if (warehouseFilter) params.warehouseId = warehouseFilter;
      if (search) params.search = search;
      const { data } = await api.get('/inventory', { params });
      setItems(data.content || []);
    } catch (err) {
      setError(extractError(err));
    }
  };

  useEffect(() => {
    api.get('/warehouses').then((r) => setWarehouses(r.data)).catch(() => {});
  }, []);

  useEffect(() => { loadInventory(); }, [warehouseFilter, search]);

  const handleAdjust = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.post('/inventory/adjust', {
        productId: adjustItem.productId,
        warehouseId: adjustItem.warehouseId,
        newAvailableQuantity: Number(newQty),
        remarks
      });
      setAdjustItem(null);
      loadInventory();
    } catch (err) {
      setError(extractError(err));
    }
  };

  return (
    <div>
      {error && <div className="alert-banner alert-error">{error}</div>}
      <div className="card">
        <div className="toolbar">
          <div className="toolbar-group">
            <div style={{ position: 'relative' }}>
              <Search size={15} style={{ position: 'absolute', left: 10, top: 11, color: '#94a3b8' }} />
              <input
                className="input"
                style={{ paddingLeft: 32, width: 240 }}
                placeholder="Filter by product or SKU..."
                value={search}
                onChange={(e) => setSearch(e.target.value)}
              />
            </div>
            <select className="select" value={warehouseFilter} onChange={(e) => setWarehouseFilter(e.target.value)}>
              <option value="">All Warehouses</option>
              {warehouses.map((w) => <option key={w.id} value={w.id}>{w.name}</option>)}
            </select>
          </div>
        </div>

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>SKU</th>
                <th>Product</th>
                <th>Warehouse</th>
                <th>Available</th>
                <th>Reserved</th>
                <th>Min Level</th>
                <th>Status</th>
                {canOperate && <th>Action</th>}
              </tr>
            </thead>
            <tbody>
              {items.map((item) => (
                <tr key={item.id}>
                  <td><strong>{item.productSku}</strong></td>
                  <td>{item.productName}</td>
                  <td>{item.warehouseName}</td>
                  <td><strong>{item.availableQuantity}</strong></td>
                  <td>{item.reservedQuantity}</td>
                  <td>{item.minStockLevel}</td>
                  <td>
                    {item.lowStock
                      ? <span className="badge badge-danger">Low Stock</span>
                      : <span className="badge badge-success">Healthy</span>}
                  </td>
                  {canOperate && (
                    <td>
                      <button
                        className="btn btn-secondary btn-sm"
                        onClick={() => {
                          setAdjustItem(item);
                          setNewQty(item.availableQuantity);
                          setRemarks('Cycle count adjustment');
                        }}
                      >
                        <SlidersHorizontal size={13} /> Adjust
                      </button>
                    </td>
                  )}
                </tr>
              ))}
              {items.length === 0 && (
                <tr><td colSpan={8} style={{ textAlign: 'center', color: 'var(--text-muted)' }}>No inventory records found.</td></tr>
              )}
            </tbody>
          </table>
        </div>
      </div>

      {adjustItem && (
        <div className="modal-backdrop">
          <div className="modal">
            <div className="modal-header">
              <h3>Adjust Stock — {adjustItem.productSku}</h3>
              <button className="btn btn-secondary btn-sm" onClick={() => setAdjustItem(null)}>Close</button>
            </div>
            <p style={{ fontSize: '0.85rem', color: 'var(--text-muted)', marginBottom: 14 }}>
              Warehouse: <strong>{adjustItem.warehouseName}</strong> | Current Available: <strong>{adjustItem.availableQuantity}</strong>
            </p>
            <form onSubmit={handleAdjust}>
              <div className="field">
                <label>New Available Quantity</label>
                <input className="input" type="number" min="0" value={newQty} onChange={(e) => setNewQty(e.target.value)} required />
              </div>
              <div className="field">
                <label>Remarks</label>
                <input className="input" value={remarks} onChange={(e) => setRemarks(e.target.value)} required />
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-secondary" onClick={() => setAdjustItem(null)}>Cancel</button>
                <button type="submit" className="btn btn-primary">Confirm Adjustment</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
