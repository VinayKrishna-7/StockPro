import { useEffect, useState } from 'react';
import { Plus, Link2 } from 'lucide-react';
import api, { extractError } from '../services/api';
import { useAuth } from '../context/AuthContext';

const emptySupplier = { name: '', contactPerson: '', email: '', phone: '', address: '' };

export default function SuppliersPage() {
  const { hasRole } = useAuth();
  const canManage = hasRole('ADMIN', 'PURCHASE_MANAGER');

  const [suppliers, setSuppliers] = useState([]);
  const [products, setProducts] = useState([]);
  const [selectedSupplier, setSelectedSupplier] = useState(null);
  const [mappedProducts, setMappedProducts] = useState([]);
  const [supplierModal, setSupplierModal] = useState(false);
  const [form, setForm] = useState(emptySupplier);
  const [mapForm, setMapForm] = useState({ productId: '', supplyPrice: '', leadTimeDays: 5 });
  const [error, setError] = useState('');

  const loadSuppliers = async () => {
    try {
      const { data } = await api.get('/suppliers');
      setSuppliers(data);
    } catch (err) {
      setError(extractError(err));
    }
  };

  useEffect(() => {
    loadSuppliers();
    api.get('/products', { params: { size: 100 } })
      .then((r) => {
        const list = r.data.content || [];
        setProducts(list);
        setMapForm((prev) => ({ ...prev, productId: list[0]?.id || '' }));
      })
      .catch(() => {});
  }, []);

  const openMapping = async (supplier) => {
    setSelectedSupplier(supplier);
    try {
      const { data } = await api.get(`/suppliers/${supplier.id}/products`);
      setMappedProducts(data);
    } catch (err) {
      setError(extractError(err));
    }
  };

  const handleCreateSupplier = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.post('/suppliers', form);
      setSupplierModal(false);
      setForm(emptySupplier);
      loadSuppliers();
    } catch (err) {
      setError(extractError(err));
    }
  };

  const handleMapProduct = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.post(`/suppliers/${selectedSupplier.id}/products`, {
        productId: Number(mapForm.productId),
        supplyPrice: Number(mapForm.supplyPrice),
        leadTimeDays: Number(mapForm.leadTimeDays)
      });
      openMapping(selectedSupplier);
      setMapForm((prev) => ({ ...prev, supplyPrice: '' }));
    } catch (err) {
      setError(extractError(err));
    }
  };

  return (
    <div>
      {error && <div className="alert-banner alert-error">{error}</div>}
      <div className="card">
        <div className="toolbar">
          <h3>Registered Suppliers</h3>
          {canManage && (
            <button className="btn btn-primary" onClick={() => setSupplierModal(true)}>
              <Plus size={16} /> Register Supplier
            </button>
          )}
        </div>

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Supplier Name</th>
                <th>Contact Person</th>
                <th>Email</th>
                <th>Phone</th>
                <th>Address</th>
                <th>Products</th>
              </tr>
            </thead>
            <tbody>
              {suppliers.map((s) => (
                <tr key={s.id}>
                  <td><strong>{s.name}</strong></td>
                  <td>{s.contactPerson || '—'}</td>
                  <td>{s.email}</td>
                  <td>{s.phone || '—'}</td>
                  <td>{s.address || '—'}</td>
                  <td>
                    <button className="btn btn-secondary btn-sm" onClick={() => openMapping(s)}>
                      <Link2 size={13} /> Product Mapping
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {supplierModal && (
        <div className="modal-backdrop">
          <div className="modal">
            <div className="modal-header">
              <h3>Register Supplier</h3>
              <button className="btn btn-secondary btn-sm" onClick={() => setSupplierModal(false)}>Close</button>
            </div>
            <form onSubmit={handleCreateSupplier}>
              <div className="field">
                <label>Supplier Name</label>
                <input className="input" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required />
              </div>
              <div className="form-grid">
                <div className="field">
                  <label>Contact Person</label>
                  <input className="input" value={form.contactPerson} onChange={(e) => setForm({ ...form, contactPerson: e.target.value })} />
                </div>
                <div className="field">
                  <label>Email</label>
                  <input className="input" type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} required />
                </div>
              </div>
              <div className="field">
                <label>Phone</label>
                <input className="input" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} />
              </div>
              <div className="field">
                <label>Address</label>
                <input className="input" value={form.address} onChange={(e) => setForm({ ...form, address: e.target.value })} />
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-secondary" onClick={() => setSupplierModal(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary">Save Supplier</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {selectedSupplier && (
        <div className="modal-backdrop">
          <div className="modal">
            <div className="modal-header">
              <h3>{selectedSupplier.name} — Supplied Products</h3>
              <button className="btn btn-secondary btn-sm" onClick={() => setSelectedSupplier(null)}>Close</button>
            </div>

            <div className="table-wrap" style={{ marginBottom: 16 }}>
              <table>
                <thead>
                  <tr>
                    <th>SKU</th>
                    <th>Product</th>
                    <th>Supply Price</th>
                    <th>Lead Time</th>
                  </tr>
                </thead>
                <tbody>
                  {mappedProducts.map((mp) => (
                    <tr key={mp.id}>
                      <td><strong>{mp.productSku}</strong></td>
                      <td>{mp.productName}</td>
                      <td>${Number(mp.supplyPrice).toFixed(2)}</td>
                      <td>{mp.leadTimeDays} days</td>
                    </tr>
                  ))}
                  {mappedProducts.length === 0 && (
                    <tr><td colSpan={4} style={{ textAlign: 'center', color: 'var(--text-muted)' }}>No mapped products yet.</td></tr>
                  )}
                </tbody>
              </table>
            </div>

            {canManage && (
              <form onSubmit={handleMapProduct} style={{ borderTop: '1px solid var(--border)', paddingTop: 14 }}>
                <h4 style={{ fontSize: '0.9rem', marginBottom: 10 }}>Map Product to Supplier</h4>
                <div className="form-grid">
                  <div className="field">
                    <label>Product</label>
                    <select className="select" value={mapForm.productId} onChange={(e) => setMapForm({ ...mapForm, productId: e.target.value })}>
                      {products.map((p) => <option key={p.id} value={p.id}>{p.sku} — {p.name}</option>)}
                    </select>
                  </div>
                  <div className="field">
                    <label>Supply Price ($)</label>
                    <input className="input" type="number" step="0.01" min="0.01" value={mapForm.supplyPrice} onChange={(e) => setMapForm({ ...mapForm, supplyPrice: e.target.value })} required />
                  </div>
                  <div className="field">
                    <label>Lead Time (Days)</label>
                    <input className="input" type="number" min="1" value={mapForm.leadTimeDays} onChange={(e) => setMapForm({ ...mapForm, leadTimeDays: e.target.value })} required />
                  </div>
                </div>
                <button type="submit" className="btn btn-primary btn-sm">Add / Update Mapping</button>
              </form>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
