const BASE = '/api/products'

export async function fetchProducts() {
  const res = await fetch(BASE)
  if (!res.ok) throw new Error('Failed to fetch products')
  return res.json()
}

export async function fetchProduct(id) {
  const res = await fetch(`${BASE}/${id}`)
  if (!res.ok) throw new Error('Product not found')
  return res.json()
}

export async function fetchStock(id) {
  const res = await fetch(`${BASE}/${id}/stock`)
  if (!res.ok) throw new Error('Failed to fetch stock')
  return res.json()
}

export async function createProduct(data) {
  const res = await fetch(BASE, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(data),
  })
  if (!res.ok) {
    const err = await res.json()
    throw new Error(err.message || 'Failed to create product')
  }
  return res.json()
}

export async function updateProduct(id, data) {
  const res = await fetch(`${BASE}/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(data),
  })
  if (!res.ok) {
    const err = await res.json()
    throw new Error(err.message || 'Failed to update product')
  }
  return res.json()
}
