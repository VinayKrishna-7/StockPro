import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Package, Warehouse, Boxes, AlertTriangle, ClipboardList, ArrowRight } from 'lucide-react';
import api, { extractError } from '../services/api';

export default function AdminDashboardPage() {
  const [summary, setSummary] = useState(null);
  const [warehouses, setWarehouses] = useState([]);
  const [error, setError] = useState('');

  useEffect(() => {
    Promise.all([api.get('/dashboard/summary'), api.get('/warehouses')])
      .then(([sumRes, whRes]) => {
        setSummary(sumRes.data);
        setWarehouses(whRes.data || []);
      })
      .catch((err) => setError(extractError(err)));
  }, []);

  if (error) return <div className="alert-banner alert-error">{error}</div>;
  if (!summary) return <div className="card" style={{ color: 'var(--text-muted)' }}>Loading overview...</div>;

  const metrics = [
    { label: 'Products', value: summary.totalProducts, icon: Package },
    { label: 'Warehouses', value: summary.totalWarehouses, icon: Warehouse },
    { label: 'Available Units', value: summary.totalAvailableInventory.toLocaleString(), icon: Boxes },
    { label: 'Low Stock', value: summary.lowStockCount, icon: AlertTriangle, alert: summary.lowStockCount > 0 },
    { label: 'Open Orders', value: summary.pendingPurchaseOrders, icon: ClipboardList }
  ];

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
      <div className="toolbar" style={{ marginBottom: 0 }}>
        <div>
          <h2 style={{ fontSize: '1.15rem', fontWeight: 600, letterSpacing: '-0.02em' }}>
            Inventory Overview
          </h2>
          <p style={{ fontSize: '0.83rem', color: 'var(--text-muted)', marginTop: 2 }}>
            Live stock totals, warehouse capacity, and items needing reorder.
          </p>
        </div>
        <div className="toolbar-group">
          <Link to="/stock-in" className="btn btn-secondary btn-sm">Record Stock In</Link>
          <Link to="/transfers" className="btn btn-secondary btn-sm">New Transfer</Link>
          <Link to="/purchase-orders" className="btn btn-primary btn-sm">
            Create Order <ArrowRight size={13} />
          </Link>
        </div>
      </div>

      <div className="kpi-grid">
        {metrics.map((m) => {
          const Icon = m.icon;
          return (
            <div className="card kpi-card" key={m.label}>
              <div className="kpi-header">
                <span className="kpi-label">{m.label}</span>
                <Icon size={16} strokeWidth={1.75} color={m.alert ? 'var(--danger)' : 'var(--text-muted)'} />
              </div>
              <div className="kpi-value" style={m.alert ? { color: 'var(--danger)' } : undefined}>
                {m.value}
              </div>
            </div>
          );
        })}
      </div>

      <div className="split-grid">
        <div className="card">
          <div className="toolbar">
            <div>
              <h3 style={{ fontSize: '0.95rem', fontWeight: 600 }}>Low Stock Attention</h3>
              <p style={{ fontSize: '0.79rem', color: 'var(--text-muted)', marginTop: 2 }}>
                Items at or below minimum stock threshold.
              </p>
            </div>
            <Link to="/inventory" className="btn btn-secondary btn-sm">View Inventory</Link>
          </div>

          {summary.lowStockItems?.length === 0 ? (
            <p style={{ color: 'var(--text-muted)', fontSize: '0.85rem' }}>
              All inventory levels are currently healthy.
            </p>
          ) : (
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>SKU</th>
                    <th>Product</th>
                    <th>Warehouse</th>
                    <th>Available</th>
                    <th>Min</th>
                  </tr>
                </thead>
                <tbody>
                  {summary.lowStockItems.map((item) => (
                    <tr key={item.id}>
                      <td style={{ fontWeight: 600 }}>{item.productSku}</td>
                      <td>{item.productName}</td>
                      <td style={{ color: 'var(--text-muted)' }}>{item.warehouseName}</td>
                      <td>
                        <span className="badge badge-danger">{item.availableQuantity}</span>
                      </td>
                      <td>{item.minStockLevel}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>

        <div className="card" style={{ alignSelf: 'start' }}>
          <div className="toolbar">
            <div>
              <h3 style={{ fontSize: '0.95rem', fontWeight: 600 }}>Warehouse Capacity</h3>
              <p style={{ fontSize: '0.79rem', color: 'var(--text-muted)', marginTop: 2 }}>
                Current space utilization across hubs.
              </p>
            </div>
            <Link to="/warehouses" className="btn btn-secondary btn-sm">Manage</Link>
          </div>

          <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
            {warehouses.map((w) => (
              <div key={w.id}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'baseline', marginBottom: 6 }}>
                  <div>
                    <span style={{ fontWeight: 600, fontSize: '0.86rem' }}>{w.name}</span>
                    <span style={{ fontSize: '0.76rem', color: 'var(--text-muted)', marginLeft: 8 }}>
                      {w.location}
                    </span>
                  </div>
                  <span style={{ fontSize: '0.78rem', fontWeight: 600, fontVariantNumeric: 'tabular-nums' }}>
                    {w.utilizationPercent}%
                  </span>
                </div>
                <div className="progress-track">
                  <div
                    className="progress-fill"
                    style={{
                      width: `${Math.min(100, w.utilizationPercent)}%`,
                      background: w.utilizationPercent > 85 ? 'var(--danger)' : 'var(--accent)'
                    }}
                  />
                </div>
                <div style={{ fontSize: '0.75rem', color: 'var(--text-muted)', marginTop: 4 }}>
                  {w.usedCapacity.toLocaleString()} / {w.capacity.toLocaleString()} units used
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
