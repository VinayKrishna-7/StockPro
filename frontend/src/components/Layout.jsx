import { NavLink, Outlet, useLocation } from 'react-router-dom';
import {
  LayoutDashboard, Package, Tags, Warehouse, Boxes,
  ArrowDownToLine, ArrowUpFromLine, ArrowLeftRight,
  Truck, ClipboardList, BarChart3, LogOut, Moon, Sun
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';

const navGroups = [
  {
    label: 'Overview',
    items: [
      { to: '/', label: 'Home', icon: LayoutDashboard, end: true },
      { to: '/reports', label: 'Reports', icon: BarChart3 }
    ]
  },
  {
    label: 'Catalog',
    items: [
      { to: '/products', label: 'Products', icon: Package },
      { to: '/categories', label: 'Categories', icon: Tags },
      { to: '/warehouses', label: 'Warehouses', icon: Warehouse }
    ]
  },
  {
    label: 'Operations',
    items: [
      { to: '/inventory', label: 'Inventory', icon: Boxes },
      { to: '/stock-in', label: 'Stock In', icon: ArrowDownToLine },
      { to: '/stock-out', label: 'Stock Out', icon: ArrowUpFromLine },
      { to: '/transfers', label: 'Transfers', icon: ArrowLeftRight }
    ]
  },
  {
    label: 'Purchasing',
    items: [
      { to: '/suppliers', label: 'Suppliers', icon: Truck },
      { to: '/purchase-orders', label: 'Purchase Orders', icon: ClipboardList }
    ]
  }
];

const pageTitles = {
  '/': 'Overview',
  '/products': 'Products',
  '/categories': 'Categories',
  '/warehouses': 'Warehouses',
  '/inventory': 'Inventory',
  '/stock-in': 'Stock In',
  '/stock-out': 'Stock Out',
  '/transfers': 'Stock Transfers',
  '/suppliers': 'Suppliers',
  '/purchase-orders': 'Purchase Orders',
  '/reports': 'Reports'
};

const roleLabels = {
  ADMIN: 'Administrator',
  WAREHOUSE_MANAGER: 'Warehouse Manager',
  INVENTORY_STAFF: 'Inventory Staff',
  PURCHASE_MANAGER: 'Purchase Manager'
};

export default function Layout() {
  const { user, logout } = useAuth();
  const { theme, toggleTheme } = useTheme();
  const { pathname } = useLocation();

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="sidebar-brand">
          <div className="brand-mark">SP</div>
          <span className="brand-title">StockPro</span>
        </div>

        <nav className="sidebar-nav">
          {navGroups.map((group) => (
            <div key={group.label}>
              <div className="nav-section-label">{group.label}</div>
              {group.items.map((item) => {
                const Icon = item.icon;
                return (
                  <NavLink
                    key={item.to}
                    to={item.to}
                    end={item.end}
                    className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}
                  >
                    <Icon size={16} strokeWidth={1.75} />
                    <span>{item.label}</span>
                  </NavLink>
                );
              })}
            </div>
          ))}
        </nav>

        <div className="sidebar-footer">
          <div className="user-chip">
            <div className="user-chip-name">{user?.fullName || user?.username}</div>
            <div className="user-chip-role">{roleLabels[user?.role] || user?.role}</div>
          </div>
          <button
            className="btn btn-secondary btn-sm"
            onClick={logout}
            title="Sign out"
          >
            <LogOut size={14} />
          </button>
        </div>
      </aside>

      <div className="main-area">
        <header className="topbar">
          <h1 className="topbar-title">{pageTitles[pathname] || 'StockPro'}</h1>
          <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
            <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>
              {roleLabels[user?.role] || user?.role}
            </span>
            <button
              className="btn btn-secondary btn-sm"
              onClick={toggleTheme}
              title={theme === 'dark' ? 'Switch to light mode' : 'Switch to dark mode'}
              aria-label="Toggle color theme"
            >
              {theme === 'dark' ? <Sun size={14} /> : <Moon size={14} />}
            </button>
          </div>
        </header>

        <main className="content">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
