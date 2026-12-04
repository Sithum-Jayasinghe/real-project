import { useState, useEffect, useRef } from 'react'
import { fetchOrders, fetchOrder, createOrder } from '../api/orders'
import { fetchProducts } from '../api/products'

export default function OrdersPage() {
  const [orders, setOrders]       = useState([])
  const [products, setProducts]   = useState([])
  const [loading, setLoading]     = useState(true)
  const [error, setError]         = useState('')
  const [successMsg, setSuccess]  = useState('')
  const [showForm, setShowForm]   = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const pollRef = useRef({})

  // form state
  const [customerName, setCustomerName]   = useState('')
  const [customerEmail, setCustomerEmail] = useState('')
  const [items, setItems] = useState([{ productId: '', quantity: 1, unitPrice: '' }])

  useEffect(() => {
    loadOrders()
    loadProducts()
    return () => Object.values(pollRef.current).forEach(clearInterval)
  }, [])

  async function loadOrders() {
    setLoading(true)
    setError('')
    try {
      const data = await fetchOrders()
      setOrders(data)
    } catch (e) {
      setError(e.message)
    } finally {
      setLoading(false)
    }
  }

  async function loadProducts() {
    try {
      const data = await fetchProducts()
      setProducts(data)
    } catch { /* ignore if inventory service not up */ }
  }

  // Poll a PENDING order every 3s until it reaches CONFIRMED or REJECTED
  function pollOrder(orderId) {
    if (pollRef.current[orderId]) return
    pollRef.current[orderId] = setInterval(async () => {
      try {
        const updated = await fetchOrder(orderId)
        if (updated.status !== 'PENDING') {
          clearInterval(pollRef.current[orderId])
          delete pollRef.current[orderId]
          setOrders(prev => prev.map(o => o.id === orderId ? updated : o))
        }
      } catch { /* keep polling */ }
    }, 3000)
  }

  async function handleSubmit(e) {
    e.preventDefault()
    setSubmitting(true)
    setError('')
    try {
      const payload = {
        customerName,
        customerEmail,
        items: items.map(i => ({
          productId: parseInt(i.productId),
          quantity: parseInt(i.quantity),
          unitPrice: parseFloat(i.unitPrice),
        })),
      }
      const created = await createOrder(payload)
      setSuccess(`Order #${created.id} placed — waiting for inventory check…`)
      setTimeout(() => setSuccess(''), 5000)
      setOrders(prev => [created, ...prev])
      pollOrder(created.id)
      setCustomerName(''); setCustomerEmail('')
      setItems([{ productId: '', quantity: 1, unitPrice: '' }])
      setShowForm(false)
    } catch (e) {
      setError(e.message)
    } finally {
      setSubmitting(false)
    }
  }

  function addItem() {
    setItems([...items, { productId: '', quantity: 1, unitPrice: '' }])
  }

  function removeItem(idx) {
    setItems(items.filter((_, i) => i !== idx))
  }

  function updateItem(idx, field, value) {
    const copy = [...items]
    copy[idx] = { ...copy[idx], [field]: value }
    // auto-fill unit price when product is selected
    if (field === 'productId') {
      const product = products.find(p => p.id === parseInt(value))
      if (product) copy[idx].unitPrice = product.price
    }
    setItems(copy)
  }

  function statusBadge(status) {
    const map = {
      PENDING:   'badge-warning',
      CONFIRMED: 'badge-success',
      REJECTED:  'badge-danger',
    }
    return <span className={`badge ${map[status] || 'badge-warning'}`}>{status}</span>
  }

  return (
    <div className="page">
      <div className="page-header">
        <h1>🛒 Orders</h1>
        <button className="btn btn-primary" onClick={() => setShowForm(!showForm)}>
          {showForm ? '✕ Cancel' : '+ Place Order'}
        </button>
      </div>

      {successMsg && <div className="alert alert-success">{successMsg}</div>}
      {error      && <div className="alert alert-error">{error}</div>}

      {showForm && (
        <div className="card form-card">
          <h2>New Order</h2>
          <form onSubmit={handleSubmit} className="form">
            <div className="form-row-2">
              <div className="form-row">
                <label>Customer Name *</label>
                <input required value={customerName}
                  onChange={e => setCustomerName(e.target.value)}
                  placeholder="Sithum Jayasinghe" />
              </div>
              <div className="form-row">
                <label>Customer Email *</label>
                <input required type="email" value={customerEmail}
                  onChange={e => setCustomerEmail(e.target.value)}
                  placeholder="sithum@example.com" />
              </div>
            </div>

            <div className="items-section">
              <div className="items-header">
                <label>Order Items *</label>
                <button type="button" className="btn btn-outline btn-sm" onClick={addItem}>
                  + Add Item
                </button>
              </div>
              {items.map((item, idx) => (
                <div key={idx} className="item-row">
                  <select required value={item.productId}
                    onChange={e => updateItem(idx, 'productId', e.target.value)}>
                    <option value="">Select product…</option>
                    {products.map(p => (
                      <option key={p.id} value={p.id}>
                        {p.productName} (${Number(p.price).toFixed(2)})
                      </option>
                    ))}
                  </select>
                  <input type="number" min="1" required value={item.quantity}
                    onChange={e => updateItem(idx, 'quantity', e.target.value)}
                    placeholder="Qty" style={{ width: '80px' }} />
                  <input type="number" min="0" step="0.01" required value={item.unitPrice}
                    onChange={e => updateItem(idx, 'unitPrice', e.target.value)}
                    placeholder="Unit price" style={{ width: '110px' }} />
                  {items.length > 1 && (
                    <button type="button" className="btn btn-danger btn-sm"
                      onClick={() => removeItem(idx)}>✕</button>
                  )}
                </div>
              ))}
            </div>

            <button className="btn btn-primary" type="submit" disabled={submitting}>
              {submitting ? 'Placing…' : 'Place Order'}
            </button>
          </form>
        </div>
      )}

      {loading ? (
        <div className="loading">Loading orders…</div>
      ) : (
        <div className="table-wrapper">
          <table className="table">
            <thead>
              <tr>
                <th>ID</th>
                <th>Customer</th>
                <th>Email</th>
                <th>Total</th>
                <th>Status</th>
                <th>Items</th>
                <th>Created</th>
              </tr>
            </thead>
            <tbody>
              {orders.length === 0 ? (
                <tr><td colSpan="7" className="empty">No orders yet</td></tr>
              ) : orders.map(o => (
                <tr key={o.id}
                  className={o.status === 'PENDING' ? 'row-pending' : ''}>
                  <td>#{o.id}</td>
                  <td><strong>{o.customerName}</strong></td>
                  <td className="muted">{o.customerEmail}</td>
                  <td>${Number(o.totalAmount).toFixed(2)}</td>
                  <td>{statusBadge(o.status)}</td>
                  <td className="muted">{o.items?.length ?? 0} item(s)</td>
                  <td className="muted">
                    {new Date(o.createdAt).toLocaleString()}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <button className="btn btn-outline refresh-btn" onClick={loadOrders}>↻ Refresh</button>
    </div>
  )
}
