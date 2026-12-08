import { useEffect, useState } from 'react';
import { Download } from 'lucide-react';
import api, { extractError } from '../services/api';

export default function ReportsPage() {
  const [warehouseReports, setWarehouseReports] = useState([]);
  const [purchaseReport, setPurchaseReport] = useState(null);
  const [movements, setMovements] = useState([]);
  const [typeFilter, setTypeFilter] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    Promise.all([api.get('/reports/warehouses'), api.get('/reports/purchases')])
      .then(([wRes, pRes]) => {
        setWarehouseReports(wRes.data || []);
        setPurchaseReport(pRes.data);
      })
      .catch((err) => setError(extractError(err)));
  }, []);

  useEffect(() => {
    const params = { size: 30 };
    if (typeFilter) params.type = typeFilter;
    api.get('/inventory/history', { params })
      .then((r) => setMovements(r.data.content || []))
      .catch(() => {});
  }, [typeFilter]);

  const exportCsv = () => {
    const rows = [
      ['Warehouse Code', 'Warehouse Name', 'Location', 'Capacity', 'Available Units', 'Reserved Units', 'Inventory Value'],
      ...warehouseReports.map((w) => [
        w.warehouseCode, w.warehouseName, w.location, w.capacity,
        w.totalAvailableUnits, w.totalReservedUnits, w.totalInventoryValue
      ])
    ];
    const csv = rows.map((r) => r.map((v) => `"${v}"`).join(',')).join('\n');
    const blob = new Blob([csv], { type: 'text/csv' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = 'stockpro-warehouse-report.csv';
    a.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
      {error && <div className="alert-banner alert-error">{error}</div>}

      <div className="card">
        <div className="toolbar">
          <h3>Warehouse-Wise Stock & Valuation Report</h3>
          <button className="btn btn-secondary btn-sm" onClick={exportCsv}>
            <Download size={14} /> Export CSV
          </button>
        </div>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Code</th>
                <th>Warehouse</th>
                <th>Location</th>
                <th>Distinct SKUs</th>
                <th>Available Units</th>
                <th>Reserved Units</th>
                <th>Stock Value</th>
              </tr>
            </thead>
            <tbody>
              {warehouseReports.map((w) => (
                <tr key={w.warehouseId}>
                  <td><strong>{w.warehouseCode}</strong></td>
                  <td>{w.warehouseName}</td>
                  <td>{w.location}</td>
                  <td>{w.distinctSkuCount}</td>
                  <td>{w.totalAvailableUnits}</td>
                  <td>{w.totalReservedUnits}</td>
                  <td><strong>${Number(w.totalInventoryValue).toLocaleString()}</strong></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {purchaseReport && (
        <div className="kpi-grid">
          <div className="card">
            <div className="kpi-label">Total Purchase Orders</div>
            <div className="kpi-value">{purchaseReport.totalOrders}</div>
          </div>
          <div className="card">
            <div className="kpi-label">Open Purchase Orders</div>
            <div className="kpi-value">{purchaseReport.openOrders}</div>
          </div>
          <div className="card">
            <div className="kpi-label">Received Orders</div>
            <div className="kpi-value">{purchaseReport.receivedOrders}</div>
          </div>
          <div className="card">
            <div className="kpi-label">Total Procurement Spend</div>
            <div className="kpi-value">${Number(purchaseReport.totalSpend).toLocaleString()}</div>
          </div>
        </div>
      )}

      <div className="card">
        <div className="toolbar">
          <h3>Stock Movement Audit Report</h3>
          <select className="select" value={typeFilter} onChange={(e) => setTypeFilter(e.target.value)}>
            <option value="">All Movement Types</option>
            <option value="STOCK_IN">STOCK_IN</option>
            <option value="STOCK_OUT">STOCK_OUT</option>
            <option value="ADJUSTMENT">ADJUSTMENT</option>
            <option value="TRANSFER_IN">TRANSFER_IN</option>
            <option value="TRANSFER_OUT">TRANSFER_OUT</option>
            <option value="PO_RECEIPT">PO_RECEIPT</option>
          </select>
        </div>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Type</th>
                <th>SKU</th>
                <th>Product</th>
                <th>Warehouse</th>
                <th>Quantity</th>
                <th>Reference</th>
                <th>Performed By</th>
              </tr>
            </thead>
            <tbody>
              {movements.map((m) => (
                <tr key={m.id}>
                  <td><span className="badge badge-primary">{m.movementType}</span></td>
                  <td><strong>{m.productSku}</strong></td>
                  <td>{m.productName}</td>
                  <td>{m.warehouseName}</td>
                  <td>{m.quantity}</td>
                  <td>{m.referenceCode || '—'}</td>
                  <td>{m.performedBy}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
