import { useEffect, useState } from 'react';
import { CheckCircle, XCircle, ArrowRight } from 'lucide-react';
import api, { extractError } from '../services/api';
import { useAuth } from '../context/AuthContext';

export default function StockTransfersPage() {
  const { hasRole } = useAuth();
  const canApprove = hasRole('ADMIN', 'WAREHOUSE_MANAGER');

  const [transfers, setTransfers] = useState([]);
  const [products, setProducts] = useState([]);
  const [warehouses, setWarehouses] = useState([]);
  const [form, setForm] = useState({ productId: '', sourceWarehouseId: '', destinationWarehouseId: '', quantity: 5, notes: '' });
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadTransfers = async () => {
    try {
      const { data } = await api.get('/transfers', { params: { size: 30 } });
      setTransfers(data.content || []);
    } catch (err) {
      setError(extractError(err));
    }
  };

  useEffect(() => {
    Promise.all([api.get('/products', { params: { size: 100 } }), api.get('/warehouses')])
      .then(([pRes, wRes]) => {
        const prods = pRes.data.content || [];
        const whs = wRes.data || [];
        setProducts(prods);
        setWarehouses(whs);
        setForm((prev) => ({
          ...prev,
          productId: prods[0]?.id || '',
          sourceWarehouseId: whs[0]?.id || '',
          destinationWarehouseId: whs[1]?.id || whs[0]?.id || ''
        }));
      })
      .catch(() => {});
    loadTransfers();
  }, []);

  const handleCreate = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      await api.post('/transfers', {
        productId: Number(form.productId),
        sourceWarehouseId: Number(form.sourceWarehouseId),
        destinationWarehouseId: Number(form.destinationWarehouseId),
        quantity: Number(form.quantity),
        notes: form.notes
      });
      setSuccess('Stock transfer initiated and stock reserved at source warehouse.');
      setForm((prev) => ({ ...prev, notes: '' }));
      loadTransfers();
    } catch (err) {
      setError(extractError(err));
    }
  };

  const handleAction = async (id, action) => {
    setError('');
    try {
      await api.post(`/transfers/${id}/${action}`);
      loadTransfers();
    } catch (err) {
      setError(extractError(err));
    }
  };

  const statusBadge = (status) => {
    if (status === 'COMPLETED') return 'badge-success';
    if (status === 'CANCELLED') return 'badge-danger';
    return 'badge-warning';
  };

  return (
    <div className="split-grid">
      <div className="card" style={{ alignSelf: 'start' }}>
        <h3 style={{ marginBottom: 14 }}>Initiate Stock Transfer</h3>
        {error && <div className="alert-banner alert-error">{error}</div>}
        {success && <div className="alert-banner alert-success">{success}</div>}
        <form onSubmit={handleCreate}>
          <div className="field">
            <label>Product</label>
            <select className="select" value={form.productId} onChange={(e) => setForm({ ...form, productId: e.target.value })} required>
              {products.map((p) => <option key={p.id} value={p.id}>{p.sku} — {p.name}</option>)}
            </select>
          </div>
          <div className="field">
            <label>Source Warehouse</label>
            <select className="select" value={form.sourceWarehouseId} onChange={(e) => setForm({ ...form, sourceWarehouseId: e.target.value })} required>
              {warehouses.map((w) => <option key={w.id} value={w.id}>{w.name}</option>)}
            </select>
          </div>
          <div className="field">
            <label>Destination Warehouse</label>
            <select className="select" value={form.destinationWarehouseId} onChange={(e) => setForm({ ...form, destinationWarehouseId: e.target.value })} required>
              {warehouses.map((w) => <option key={w.id} value={w.id}>{w.name}</option>)}
            </select>
          </div>
          <div className="field">
            <label>Quantity</label>
            <input className="input" type="number" min="1" value={form.quantity} onChange={(e) => setForm({ ...form, quantity: e.target.value })} required />
          </div>
          <div className="field">
            <label>Notes</label>
            <input className="input" value={form.notes} onChange={(e) => setForm({ ...form, notes: e.target.value })} placeholder="Reason for transfer" />
          </div>
          <button type="submit" className="btn btn-primary">Initiate Transfer</button>
        </form>
      </div>

      <div className="card">
        <h3 style={{ marginBottom: 14 }}>Transfer History</h3>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Transfer #</th>
                <th>Product</th>
                <th>Route</th>
                <th>Qty</th>
                <th>Status</th>
                {canApprove && <th>Actions</th>}
              </tr>
            </thead>
            <tbody>
              {transfers.map((t) => (
                <tr key={t.id}>
                  <td><strong>{t.transferNumber}</strong></td>
                  <td>{t.productSku}</td>
                  <td>
                    <span style={{ display: 'inline-flex', alignItems: 'center', gap: 4, fontSize: '0.8rem' }}>
                      {t.sourceWarehouseName} <ArrowRight size={13} /> {t.destinationWarehouseName}
                    </span>
                  </td>
                  <td>{t.quantity}</td>
                  <td><span className={`badge ${statusBadge(t.status)}`}>{t.status}</span></td>
                  {canApprove && (
                    <td>
                      {t.status === 'PENDING' && (
                        <div style={{ display: 'flex', gap: 6 }}>
                          <button className="btn btn-success btn-sm" onClick={() => handleAction(t.id, 'complete')} title="Complete transfer">
                            <CheckCircle size={13} /> Complete
                          </button>
                          <button className="btn btn-danger btn-sm" onClick={() => handleAction(t.id, 'cancel')} title="Cancel">
                            <XCircle size={13} />
                          </button>
                        </div>
                      )}
                    </td>
                  )}
                </tr>
              ))}
              {transfers.length === 0 && (
                <tr><td colSpan={6} style={{ textAlign: 'center', color: 'var(--text-muted)' }}>No transfers yet.</td></tr>
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
