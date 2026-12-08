import { useEffect, useState } from 'react';
import { Plus, Pencil } from 'lucide-react';
import api, { extractError } from '../services/api';
import { useAuth } from '../context/AuthContext';

const emptyWh = { code: '', name: '', location: '', capacity: 1000, managerId: '' };

export default function WarehousesPage() {
  const { hasRole } = useAuth();
  const canManage = hasRole('ADMIN', 'WAREHOUSE_MANAGER');

  const [warehouses, setWarehouses] = useState([]);
  const [users, setUsers] = useState([]);
  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(emptyWh);
  const [error, setError] = useState('');

  const load = async () => {
    try {
      const { data } = await api.get('/warehouses');
      setWarehouses(data);
    } catch (err) {
      setError(extractError(err));
    }
  };

  useEffect(() => {
    load();
    if (canManage) {
      api.get('/users').then((r) => setUsers(r.data)).catch(() => {});
    }
  }, []);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    try {
      const payload = {
        ...form,
        capacity: Number(form.capacity),
        managerId: form.managerId ? Number(form.managerId) : null
      };
      if (editingId) {
        await api.put(`/warehouses/${editingId}`, payload);
      } else {
        await api.post('/warehouses', payload);
      }
      setModalOpen(false);
      load();
    } catch (err) {
      setError(extractError(err));
    }
  };

  return (
    <div>
      {error && <div className="alert-banner alert-error">{error}</div>}
      <div className="toolbar">
        <p style={{ color: 'var(--text-muted)', fontSize: '0.9rem' }}>
          Monitor warehouse storage capacity and assigned managers.
        </p>
        {canManage && (
          <button
            className="btn btn-primary"
            onClick={() => { setEditingId(null); setForm(emptyWh); setModalOpen(true); }}
          >
            <Plus size={16} /> Create Warehouse
          </button>
        )}
      </div>

      <div className="kpi-grid" style={{ gridTemplateColumns: 'repeat(auto-fit, minmax(310px, 1fr))' }}>
        {warehouses.map((w) => (
          <div className="card" key={w.id}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', marginBottom: 10 }}>
              <div>
                <span className="badge badge-primary" style={{ marginBottom: 6 }}>{w.code}</span>
                <h3 style={{ fontSize: '1.05rem' }}>{w.name}</h3>
                <p style={{ fontSize: '0.82rem', color: 'var(--text-muted)' }}>{w.location}</p>
              </div>
              {canManage && (
                <button
                  className="btn btn-secondary btn-sm"
                  onClick={() => {
                    setEditingId(w.id);
                    setForm({
                      code: w.code,
                      name: w.name,
                      location: w.location,
                      capacity: w.capacity,
                      managerId: w.managerId || ''
                    });
                    setModalOpen(true);
                  }}
                >
                  <Pencil size={13} />
                </button>
              )}
            </div>

            <div style={{ marginTop: 14 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.8rem', marginBottom: 5 }}>
                <span>Capacity Usage</span>
                <strong>{w.usedCapacity} / {w.capacity} ({w.utilizationPercent}%)</strong>
              </div>
              <div className="progress-track">
                <div
                  className="progress-fill"
                  style={{
                    width: `${Math.min(100, w.utilizationPercent)}%`,
                    background: w.utilizationPercent > 85 ? 'var(--danger)' : 'var(--primary)'
                  }}
                />
              </div>
            </div>

            <div style={{ marginTop: 14, paddingTop: 12, borderTop: '1px solid var(--border)', fontSize: '0.82rem' }}>
              Manager: <strong>{w.managerName}</strong>
            </div>
          </div>
        ))}
      </div>

      {modalOpen && (
        <div className="modal-backdrop">
          <div className="modal">
            <div className="modal-header">
              <h3>{editingId ? 'Edit Warehouse' : 'Create Warehouse'}</h3>
              <button className="btn btn-secondary btn-sm" onClick={() => setModalOpen(false)}>Close</button>
            </div>
            <form onSubmit={handleSubmit}>
              <div className="form-grid">
                <div className="field">
                  <label>Code</label>
                  <input className="input" value={form.code} onChange={(e) => setForm({ ...form, code: e.target.value })} required />
                </div>
                <div className="field">
                  <label>Capacity (Units)</label>
                  <input className="input" type="number" min="1" value={form.capacity} onChange={(e) => setForm({ ...form, capacity: e.target.value })} required />
                </div>
              </div>
              <div className="field">
                <label>Warehouse Name</label>
                <input className="input" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required />
              </div>
              <div className="field">
                <label>Location</label>
                <input className="input" value={form.location} onChange={(e) => setForm({ ...form, location: e.target.value })} required />
              </div>
              <div className="field">
                <label>Assigned Manager</label>
                <select className="select" value={form.managerId} onChange={(e) => setForm({ ...form, managerId: e.target.value })}>
                  <option value="">Unassigned</option>
                  {users.map((u) => (
                    <option key={u.id} value={u.id}>{u.fullName} ({u.role})</option>
                  ))}
                </select>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-secondary" onClick={() => setModalOpen(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary">{editingId ? 'Save Changes' : 'Create Warehouse'}</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
