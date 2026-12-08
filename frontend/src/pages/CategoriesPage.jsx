import { useEffect, useState } from 'react';
import { Plus, Trash2, Pencil } from 'lucide-react';
import api, { extractError } from '../services/api';
import { useAuth } from '../context/AuthContext';

export default function CategoriesPage() {
  const { hasRole } = useAuth();
  const canWrite = hasRole('ADMIN', 'WAREHOUSE_MANAGER');
  const canDelete = hasRole('ADMIN');

  const [categories, setCategories] = useState([]);
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [editingId, setEditingId] = useState(null);
  const [error, setError] = useState('');

  const load = async () => {
    try {
      const { data } = await api.get('/categories');
      setCategories(data);
    } catch (err) {
      setError(extractError(err));
    }
  };

  useEffect(() => { load(); }, []);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    try {
      if (editingId) {
        await api.put(`/categories/${editingId}`, { name, description });
      } else {
        await api.post('/categories', { name, description });
      }
      setName('');
      setDescription('');
      setEditingId(null);
      load();
    } catch (err) {
      setError(extractError(err));
    }
  };

  const handleDelete = async (id) => {
    if (!window.confirm('Delete this category?')) return;
    try {
      await api.delete(`/categories/${id}`);
      load();
    } catch (err) {
      setError(extractError(err));
    }
  };

  return (
    <div className="split-grid">
      <div className="card">
        <h3 style={{ marginBottom: 14 }}>Product Categories</h3>
        {error && <div className="alert-banner alert-error">{error}</div>}
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Name</th>
                <th>Description</th>
                {(canWrite || canDelete) && <th>Actions</th>}
              </tr>
            </thead>
            <tbody>
              {categories.map((c) => (
                <tr key={c.id}>
                  <td><strong>{c.name}</strong></td>
                  <td style={{ color: 'var(--text-muted)' }}>{c.description || '—'}</td>
                  {(canWrite || canDelete) && (
                    <td>
                      <div style={{ display: 'flex', gap: 6 }}>
                        {canWrite && (
                          <button
                            className="btn btn-secondary btn-sm"
                            onClick={() => {
                              setEditingId(c.id);
                              setName(c.name);
                              setDescription(c.description || '');
                            }}
                          >
                            <Pencil size={13} />
                          </button>
                        )}
                        {canDelete && (
                          <button className="btn btn-danger btn-sm" onClick={() => handleDelete(c.id)}>
                            <Trash2 size={13} />
                          </button>
                        )}
                      </div>
                    </td>
                  )}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {canWrite && (
        <div className="card" style={{ alignSelf: 'start' }}>
          <h3 style={{ marginBottom: 14 }}>{editingId ? 'Edit Category' : 'Add Category'}</h3>
          <form onSubmit={handleSubmit}>
            <div className="field">
              <label>Category Name</label>
              <input className="input" value={name} onChange={(e) => setName(e.target.value)} required />
            </div>
            <div className="field">
              <label>Description</label>
              <textarea className="textarea" rows={3} value={description} onChange={(e) => setDescription(e.target.value)} />
            </div>
            <div style={{ display: 'flex', gap: 8 }}>
              <button type="submit" className="btn btn-primary">
                <Plus size={15} /> {editingId ? 'Update' : 'Create Category'}
              </button>
              {editingId && (
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => { setEditingId(null); setName(''); setDescription(''); }}
                >
                  Cancel
                </button>
              )}
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
