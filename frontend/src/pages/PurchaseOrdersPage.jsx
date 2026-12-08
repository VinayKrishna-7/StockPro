import { useEffect, useState } from 'react';
import { Plus, PackageCheck, XCircle } from 'lucide-react';
import api, { extractError } from '../services/api';
import { useAuth } from '../context/AuthContext';

export default function PurchaseOrdersPage() {
  const { hasRole } = useAuth();
  const canCreate = hasRole('ADMIN', 'PURCHASE_MANAGER');
  const canReceive = hasRole('ADMIN', 'WAREHOUSE_MANAGER', 'PURCHASE_MANAGER', 'INVENTORY_STAFF');

  const [orders, setOrders] = useState([]);
  const [suppliers, setSuppliers] = useState([]);
  const [warehouses, setWarehouses] = useState([]);
  const [products, setProducts] = useState([]);
  const [modalOpen, setModalOpen] = useState(false);
  const [form, setForm] = useState({
    supplierId: '',
    warehouseId: '',
    expectedDate: '',
    productId: '',
    quantity: 20,
    unitCost: '100.00'
  });
  const [error, setError] = useState('');

  const loadOrders = async () => {
    try {
      const { data } = await api.get('/purchase-orders', { params: { size: 30 } });
      setOrders(data.content || []);
    } catch (err) {
      setError(extractError(err));
    }
  };

  useEffect(() => {
    loadOrders();
    Promise.all([
      api.get('/suppliers'),
      api.get('/warehouses'),
      api.get('/products', { params: { size: 100 } })
    ]).then(([sRes, wRes, pRes]) => {
      const sups = sRes.data || [];
      const whs = wRes.data || [];
      const prods = pRes.data.content || [];
      setSuppliers(sups);
      setWarehouses(whs);
      setProducts(prods);
      setForm((prev) => ({
        ...prev,
        supplierId: sups[0]?.id || '',
        warehouseId: whs[0]?.id || '',
        productId: prods[0]?.id || '',
        unitCost: prods[0]?.unitPrice || '100.00'
      }));
    }).catch(() => {});
  }, []);

  const handleCreate = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.post('/purchase-orders', {
        supplierId: Number(form.supplierId),
        warehouseId: Number(form.warehouseId),
        expectedDate: form.expectedDate || null,
        items: [
          {
            productId: Number(form.productId),
            quantity: Number(form.quantity),
            unitCost: Number(form.unitCost)
          }
        ]
      });
      setModalOpen(false);
      loadOrders();
    } catch (err) {
      setError(extractError(err));
    }
  };

  const handleAction = async (id, action) => {
    setError('');
    try {
      await api.post(`/purchase-orders/${id}/${action}`);
      loadOrders();
    } catch (err) {
      setError(extractError(err));
    }
  };

  const statusBadge = (s) => {
    if (s === 'RECEIVED') return 'badge-success';
    if (s === 'CANCELLED') return 'badge-danger';
    return 'badge-primary';
  };

  return (
    <div>
      {error && <div className="alert-banner alert-error">{error}</div>}
      <div className="card">
        <div className="toolbar">
          <h3>Purchase Orders</h3>
          {canCreate && (
            <button className="btn btn-primary" onClick={() => setModalOpen(true)}>
              <Plus size={16} /> Create Purchase Order
            </button>
          )}
        </div>

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>PO Number</th>
                <th>Supplier</th>
                <th>Warehouse</th>
                <th>Items</th>
                <th>Total</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {orders.map((po) => (
                <tr key={po.id}>
                  <td><strong>{po.orderNumber}</strong></td>
                  <td>{po.supplierName}</td>
                  <td>{po.warehouseName}</td>
                  <td>
                    {po.items.map((it) => (
                      <div key={it.id} style={{ fontSize: '0.8rem' }}>
                        {it.productSku} x {it.quantity}
                      </div>
                    ))}
                  </td>
                  <td><strong>${Number(po.totalAmount).toFixed(2)}</strong></td>
                  <td><span className={`badge ${statusBadge(po.status)}`}>{po.status}</span></td>
                  <td>
                    {po.status === 'ORDERED' && (
                      <div style={{ display: 'flex', gap: 6 }}>
                        {canReceive && (
                          <button className="btn btn-success btn-sm" onClick={() => handleAction(po.id, 'receive')}>
                            <PackageCheck size={13} /> Receive Stock
                          </button>
                        )}
                        {canCreate && (
                          <button className="btn btn-danger btn-sm" onClick={() => handleAction(po.id, 'cancel')}>
                            <XCircle size={13} />
                          </button>
                        )}
                      </div>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {modalOpen && (
        <div className="modal-backdrop">
          <div className="modal">
            <div className="modal-header">
              <h3>Create Purchase Order</h3>
              <button className="btn btn-secondary btn-sm" onClick={() => setModalOpen(false)}>Close</button>
            </div>
            <form onSubmit={handleCreate}>
              <div className="form-grid">
                <div className="field">
                  <label>Supplier</label>
                  <select className="select" value={form.supplierId} onChange={(e) => setForm({ ...form, supplierId: e.target.value })} required>
                    {suppliers.map((s) => <option key={s.id} value={s.id}>{s.name}</option>)}
                  </select>
                </div>
                <div className="field">
                  <label>Destination Warehouse</label>
                  <select className="select" value={form.warehouseId} onChange={(e) => setForm({ ...form, warehouseId: e.target.value })} required>
                    {warehouses.map((w) => <option key={w.id} value={w.id}>{w.name}</option>)}
                  </select>
                </div>
              </div>
              <div className="field">
                <label>Product</label>
                <select className="select" value={form.productId} onChange={(e) => setForm({ ...form, productId: e.target.value })} required>
                  {products.map((p) => <option key={p.id} value={p.id}>{p.sku} — {p.name}</option>)}
                </select>
              </div>
              <div className="form-grid">
                <div className="field">
                  <label>Quantity</label>
                  <input className="input" type="number" min="1" value={form.quantity} onChange={(e) => setForm({ ...form, quantity: e.target.value })} required />
                </div>
                <div className="field">
                  <label>Unit Cost ($)</label>
                  <input className="input" type="number" step="0.01" min="0.01" value={form.unitCost} onChange={(e) => setForm({ ...form, unitCost: e.target.value })} required />
                </div>
                <div className="field">
                  <label>Expected Delivery</label>
                  <input className="input" type="date" value={form.expectedDate} onChange={(e) => setForm({ ...form, expectedDate: e.target.value })} />
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-secondary" onClick={() => setModalOpen(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary">Submit Purchase Order</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
