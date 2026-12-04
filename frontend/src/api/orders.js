const BASE = '/api/orders'

export async function fetchOrders() {
  const res = await fetch(BASE)
  if (!res.ok) throw new Error('Failed to fetch orders')
  return res.json()
}

export async function fetchOrder(id) {
  const res = await fetch(`${BASE}/${id}`)
  if (!res.ok) throw new Error('Order not found')
  return res.json()
}

export async function createOrder(data) {
  const res = await fetch(BASE, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(data),
  })
  if (!res.ok) {
    const err = await res.json()
    throw new Error(err.message || 'Failed to create order')
  }
  return res.json()
}
