import { useEffect, useState } from 'react';
import api, { extractError } from '../services/api';

export default function StockOperationView({ mode }) {
  const isIn = mode === 'STOCK_IN';
  const [products, setProducts] = useState([]);
  const [warehouses, setWarehouses] = useState([]);
  const [history, setHistory] = useState([]);
  const [form, setForm] = useState({ productId: '', warehouseId: '', quantity: 10, referenceCode: '', remarks: '' });
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const loadHistory = async () => {
    try {
      const { data } = await api.get('/inventory/history', { params: { type: mode, size: 15 } });
      setHistory(data.content || []);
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
          warehouseId: whs[0]?.id || ''
        }));
      })
      .catch((err) => setError(extractError(err)));
    loadHistory();
  }, [mode]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    try {
      const endpoint = isIn ? '/inventory/stock-in' : '/inventory/stock-out';
      await api.post(endpoint, {
        ...form,
        productId: Number(form.productId),
        warehouseId: Number(form.warehouseId),
        quantity: Number(form.quantity)
      });
      setMessage(isIn ? 'Stock-in recorded successfully.' : 'Stock-out recorded successfully.');
      setForm((prev) => ({ ...prev, quantity: 10, referenceCode: '', remarks: '' }));
      loadHistory();
    } catch (err) {
      setError(extractError(err));
    }
  };

  return (
    <div className="split-grid">
      <div className="card" style={{ alignSelf: 'start' }}>
        <h3 style={{ marginBottom: 14 }}>{isIn ? 'Record Stock-In' : 'Record Stock-Out'}</h3>
        {error && <div className="alert-banner alert-error">{error}</div>}
        {message && <div className="alert-banner alert-success">{message}</div>}

        <form onSubmit={handleSubmit}>
          <div className="field">
            <label>Product</label>
            <select className="select" value={form.productId} onChange={(e) => setForm({ ...form, productId: e.target.value })} required>
              {products.map((p) => (
                <option key={p.id} value={p.id}>{p.sku} — {p.name}</option>
              ))}
            </select>
          </div>

          <div className="field">
            <label>Warehouse</label>
            <select className="select" value={form.warehouseId} onChange={(e) => setForm({ ...form, warehouseId: e.target.value })} required>
              {warehouses.map((w) => (
                <option key={w.id} value={w.id}>{w.code} — {w.name}</option>
              ))}
            </select>
          </div>

          <div className="form-grid">
            <div className="field">
              <label>Quantity</label>
              <input className="input" type="number" min="1" value={form.quantity} onChange={(e) => setForm({ ...form, quantity: e.target.value })} required />
            </div>
            <div className="field">
              <label>Reference Code</label>
              <input className="input" placeholder={isIn ? 'GRN-1001' : 'ORD-5501'} value={form.referenceCode} onChange={(e) => setForm({ ...form, referenceCode: e.target.value })} />
            </div>
          </div>

          <div className="field">
            <label>Remarks</label>
            <textarea className="textarea" rows={2} value={form.remarks} onChange={(e) => setForm({ ...form, remarks: e.target.value })} />
          </div>

          <button type="submit" className={`btn ${isIn ? 'btn-success' : 'btn-primary'}`}>
            {isIn ? 'Add Stock to Warehouse' : 'Dispatch Stock from Warehouse'}
          </button>
        </form>
      </div>

      <div className="card">
        <h3 style={{ marginBottom: 14 }}>Recent {isIn ? 'Stock-In' : 'Stock-Out'} Movements</h3>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Product</th>
                <th>Warehouse</th>
                <th>Qty</th>
                <th>Ref</th>
                <th>By</th>
              </tr>
            </thead>
            <tbody>
              {history.map((m) => (
                <tr key={m.id}>
                  <td>
                    <strong>{m.productSku}</strong>
                    <div style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>{m.productName}</div>
                  </td>
                  <td>{m.warehouseName}</td>
                  <td>
                    <span className={`badge ${isIn ? 'badge-success' : 'badge-warning'}`}>
                      {isIn ? '+' : '-'}{m.quantity}
                    </span>
                  </td>
                  <td>{m.referenceCode || '—'}</td>
                  <td>{m.performedBy}</td>
                </tr>
              ))}
              {history.length === 0 && (
                <tr><td colSpan={5} style={{ textAlign: 'center', color: 'var(--text-muted)' }}>No movements recorded yet.</td></tr>
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
