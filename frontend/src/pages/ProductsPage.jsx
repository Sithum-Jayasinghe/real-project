import { useState, useEffect } from 'react'
import { fetchProducts, fetchStock, createProduct } from '../api/products'

export default function ProductsPage() {
  const [products, setProducts]   = useState([])
  const [stock, setStock]         = useState({})
  const [loading, setLoading]     = useState(true)
  const [error, setError]         = useState('')
  const [showForm, setShowForm]   = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [successMsg, setSuccessMsg] = useState('')

  const [form, setForm] = useState({
    productName: '', description: '', price: '', availableQuantity: ''
  })

  useEffect(() => { load() }, [])

  async function load() {
    setLoading(true)
    setError('')
    try {
      const data = await fetchProducts()
      setProducts(data)
      // load stock for each product
      const stockMap = {}
      await Promise.all(data.map(async p => {
        try {
          const s = await fetchStock(p.id)
          stockMap[p.id] = s.availableQuantity
        } catch { stockMap[p.id] = '—' }
      }))
      setStock(stockMap)
    } catch (e) {
      setError(e.message)
    } finally {
      setLoading(false)
    }
  }

  async function handleSubmit(e) {
    e.preventDefault()
    setSubmitting(true)
    setError('')
    try {
      await createProduct({
        productName: form.productName,
        description: form.description,
        price: parseFloat(form.price),
        availableQuantity: parseInt(form.availableQuantity),
      })
      setSuccessMsg(`Product "${form.productName}" created!`)
      setForm({ productName: '', description: '', price: '', availableQuantity: '' })
      setShowForm(false)
      load()
      setTimeout(() => setSuccessMsg(''), 3000)
    } catch (e) {
      setError(e.message)
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="page">
      <div className="page-header">
        <h1>🏷️ Products</h1>
        <button className="btn btn-primary" onClick={() => setShowForm(!showForm)}>
          {showForm ? '✕ Cancel' : '+ Add Product'}
        </button>
      </div>

      {successMsg && <div className="alert alert-success">{successMsg}</div>}
      {error      && <div className="alert alert-error">{error}</div>}

      {showForm && (
        <div className="card form-card">
          <h2>New Product</h2>
          <form onSubmit={handleSubmit} className="form">
            <div className="form-row">
              <label>Product Name *</label>
              <input required value={form.productName}
                onChange={e => setForm({ ...form, productName: e.target.value })}
                placeholder="e.g. Wireless Mouse" />
            </div>
            <div className="form-row">
              <label>Description</label>
              <input value={form.description}
                onChange={e => setForm({ ...form, description: e.target.value })}
                placeholder="Optional description" />
            </div>
            <div className="form-row-2">
              <div className="form-row">
                <label>Price ($) *</label>
                <input required type="number" min="0" step="0.01" value={form.price}
                  onChange={e => setForm({ ...form, price: e.target.value })}
                  placeholder="0.00" />
              </div>
              <div className="form-row">
                <label>Quantity *</label>
                <input required type="number" min="0" value={form.availableQuantity}
                  onChange={e => setForm({ ...form, availableQuantity: e.target.value })}
                  placeholder="0" />
              </div>
            </div>
            <button className="btn btn-primary" type="submit" disabled={submitting}>
              {submitting ? 'Saving…' : 'Save Product'}
            </button>
          </form>
        </div>
      )}

      {loading ? (
        <div className="loading">Loading products…</div>
      ) : (
        <div className="table-wrapper">
          <table className="table">
            <thead>
              <tr>
                <th>ID</th>
                <th>Name</th>
                <th>Description</th>
                <th>Price</th>
                <th>Stock</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {products.length === 0 ? (
                <tr><td colSpan="6" className="empty">No products found</td></tr>
              ) : products.map(p => (
                <tr key={p.id}>
                  <td>{p.id}</td>
                  <td><strong>{p.productName}</strong></td>
                  <td className="muted">{p.description || '—'}</td>
                  <td>${Number(p.price).toFixed(2)}</td>
                  <td>{stock[p.id] ?? '…'}</td>
                  <td>
                    <span className={`badge ${stock[p.id] > 0 ? 'badge-success' : 'badge-danger'}`}>
                      {stock[p.id] > 0 ? 'In Stock' : 'Out of Stock'}
                    </span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <button className="btn btn-outline refresh-btn" onClick={load}>↻ Refresh</button>
    </div>
  )
}
