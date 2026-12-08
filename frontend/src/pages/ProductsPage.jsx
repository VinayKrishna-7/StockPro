import { useEffect, useState } from 'react';
import { Plus, Pencil, Trash2, Search } from 'lucide-react';
import api, { extractError } from '../services/api';
import { useAuth } from '../context/AuthContext';

const emptyForm = {
  sku: '',
  name: '',
  description: '',
  categoryId: '',
  unitPrice: '',
  unit: 'PCS',
  minStockLevel: 10
};

export default function ProductsPage() {
  const { hasRole } = useAuth();
  const canWrite = hasRole('ADMIN', 'WAREHOUSE_MANAGER', 'PURCHASE_MANAGER');
  const canDelete = hasRole('ADMIN');

  const [products, setProducts] = useState([]);
  const [categories, setCategories] = useState([]);
  const [search, setSearch] = useState('');
  const [categoryFilter, setCategoryFilter] = useState('');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(emptyForm);
  const [error, setError] = useState('');

  const loadProducts = async () => {
    try {
      const params = { page, size: 10 };
      if (search) params.search = search;
      if (categoryFilter) params.categoryId = categoryFilter;
      const { data } = await api.get('/products', { params });
      setProducts(data.content || []);
      setTotalPages(data.totalPages || 1);
    } catch (err) {
      setError(extractError(err));
    }
  };

  useEffect(() => {
    api.get('/categories').then((r) => setCategories(r.data)).catch(() => {});
  }, []);

  useEffect(() => {
    loadProducts();
  }, [page, search, categoryFilter]);

  const openCreate = () => {
    setEditingId(null);
    setForm({ ...emptyForm, categoryId: categories[0]?.id || '' });
    setModalOpen(true);
  };

  const openEdit = (p) => {
    setEditingId(p.id);
    setForm({
      sku: p.sku,
      name: p.name,
      description: p.description || '',
      categoryId: p.categoryId,
      unitPrice: p.unitPrice,
      unit: p.unit,
      minStockLevel: p.minStockLevel
    });
    setModalOpen(true);
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    try {
      const payload = {
        ...form,
        categoryId: Number(form.categoryId),
        unitPrice: Number(form.unitPrice),
        minStockLevel: Number(form.minStockLevel)
      };
      if (editingId) {
        await api.put(`/products/${editingId}`, payload);
      } else {
        await api.post('/products', payload);
      }
      setModalOpen(false);
      loadProducts();
    } catch (err) {
      setError(extractError(err));
    }
  };

  const handleDelete = async (id) => {
    if (!window.confirm('Archive this product?')) return;
    try {
      await api.delete(`/products/${id}`);
      loadProducts();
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
                placeholder="Search SKU or name..."
                value={search}
                onChange={(e) => { setPage(0); setSearch(e.target.value); }}
              />
            </div>
            <select
              className="select"
              value={categoryFilter}
              onChange={(e) => { setPage(0); setCategoryFilter(e.target.value); }}
            >
              <option value="">All Categories</option>
              {categories.map((c) => (
                <option key={c.id} value={c.id}>{c.name}</option>
              ))}
            </select>
          </div>
          {canWrite && (
            <button className="btn btn-primary" onClick={openCreate}>
              <Plus size={16} /> Add Product
            </button>
          )}
        </div>

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>SKU</th>
                <th>Product Name</th>
                <th>Category</th>
                <th>Unit Price</th>
                <th>Unit</th>
                <th>Min Stock</th>
                {(canWrite || canDelete) && <th>Actions</th>}
              </tr>
            </thead>
            <tbody>
              {products.map((p) => (
                <tr key={p.id}>
                  <td><strong>{p.sku}</strong></td>
                  <td>
                    <div>{p.name}</div>
                    {p.description && <small style={{ color: 'var(--text-muted)' }}>{p.description}</small>}
                  </td>
                  <td><span className="badge badge-neutral">{p.categoryName}</span></td>
                  <td>${Number(p.unitPrice).toFixed(2)}</td>
                  <td>{p.unit}</td>
                  <td>{p.minStockLevel}</td>
                  {(canWrite || canDelete) && (
                    <td>
                      <div style={{ display: 'flex', gap: 6 }}>
                        {canWrite && (
                          <button className="btn btn-secondary btn-sm" onClick={() => openEdit(p)}>
                            <Pencil size={13} />
                          </button>
                        )}
                        {canDelete && (
                          <button className="btn btn-danger btn-sm" onClick={() => handleDelete(p.id)}>
                            <Trash2 size={13} />
                          </button>
                        )}
                      </div>
                    </td>
                  )}
                </tr>
              ))}
              {products.length === 0 && (
                <tr><td colSpan={7} style={{ textAlign: 'center', color: 'var(--text-muted)' }}>No products found.</td></tr>
              )}
            </tbody>
          </table>
        </div>

        <div className="toolbar" style={{ marginTop: 14, marginBottom: 0 }}>
          <span style={{ fontSize: '0.82rem', color: 'var(--text-muted)' }}>
            Page {page + 1} of {totalPages}
          </span>
          <div className="toolbar-group">
            <button className="btn btn-secondary btn-sm" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>
              Previous
            </button>
            <button className="btn btn-secondary btn-sm" disabled={page + 1 >= totalPages} onClick={() => setPage((p) => p + 1)}>
              Next
            </button>
          </div>
        </div>
      </div>

      {modalOpen && (
        <div className="modal-backdrop">
          <div className="modal">
            <div className="modal-header">
              <h3>{editingId ? 'Update Product' : 'Add Product'}</h3>
              <button className="btn btn-secondary btn-sm" onClick={() => setModalOpen(false)}>Close</button>
            </div>
            <form onSubmit={handleSubmit}>
              <div className="form-grid">
                <div className="field">
                  <label>SKU</label>
                  <input className="input" value={form.sku} onChange={(e) => setForm({ ...form, sku: e.target.value })} required />
                </div>
                <div className="field">
                  <label>Category</label>
                  <select className="select" value={form.categoryId} onChange={(e) => setForm({ ...form, categoryId: e.target.value })} required>
                    <option value="">Select category</option>
                    {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
                  </select>
                </div>
              </div>
              <div className="field">
                <label>Product Name</label>
                <input className="input" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required />
              </div>
              <div className="field">
                <label>Description</label>
                <textarea className="textarea" rows={2} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
              </div>
              <div className="form-grid">
                <div className="field">
                  <label>Unit Price ($)</label>
                  <input className="input" type="number" step="0.01" min="0.01" value={form.unitPrice} onChange={(e) => setForm({ ...form, unitPrice: e.target.value })} required />
                </div>
                <div className="field">
                  <label>Unit</label>
                  <input className="input" value={form.unit} onChange={(e) => setForm({ ...form, unit: e.target.value })} />
                </div>
                <div className="field">
                  <label>Min Stock Level</label>
                  <input className="input" type="number" min="0" value={form.minStockLevel} onChange={(e) => setForm({ ...form, minStockLevel: e.target.value })} required />
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-secondary" onClick={() => setModalOpen(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary">{editingId ? 'Save Changes' : 'Create Product'}</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
