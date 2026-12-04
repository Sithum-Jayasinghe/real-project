import { useState } from 'react'
import ProductsPage from './pages/ProductsPage'
import OrdersPage from './pages/OrdersPage'
import './App.css'

export default function App() {
  const [page, setPage] = useState('orders')

  return (
    <div className="app">
      <header className="navbar">
        <div className="navbar-brand">
          <span className="brand-icon">📦</span>
          <span className="brand-name">Smart Order Processing</span>
        </div>
        <nav className="navbar-links">
          <button
            className={`nav-btn ${page === 'orders' ? 'active' : ''}`}
            onClick={() => setPage('orders')}
          >
            🛒 Orders
          </button>
          <button
            className={`nav-btn ${page === 'products' ? 'active' : ''}`}
            onClick={() => setPage('products')}
          >
            🏷️ Products
          </button>
        </nav>
      </header>

      <main className="main-content">
        {page === 'orders'   && <OrdersPage />}
        {page === 'products' && <ProductsPage />}
      </main>

      <footer className="footer">
        <span>Smart Order Processing System · Order Service :8081 · Inventory Service :8082</span>
      </footer>
    </div>
  )
}
