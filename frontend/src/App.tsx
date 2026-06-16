import { useState, useEffect } from 'react'

interface OrderResponse {
  id: string
  customerId: string
  sku: string
  quantity: number
  priceInCents: number
  status: string
}

interface InventoryResponse {
  sku: string
  quantity: number
}

const SKUS = ['SKU-WIDGET-001', 'SKU-GADGET-002', 'SKU-GIZMO-003']

export default function App() {
  const [customerId, setCustomerId] = useState('')
  const [sku, setSku] = useState(SKUS[0])
  const [quantity, setQuantity] = useState(1)
  const [orders, setOrders] = useState<OrderResponse[]>([])
  const [inventory, setInventory] = useState<InventoryResponse[]>([])
  const [error, setError] = useState('')

  const fetchInventory = async () => {
    const results = await Promise.all(
      SKUS.map(s => fetch(`/inventory/${s}`).then(r => r.ok ? r.json() : null))
    )
    setInventory(results.filter(Boolean))
  }

  useEffect(() => {
    fetchInventory()
  }, [])

  const placeOrder = async (e: React.FormEvent) => {
    e.preventDefault()
    setError('')
    const idempotencyKey = crypto.randomUUID()
    const res = await fetch('/orders', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ idempotencyKey, customerId, sku, quantity }),
    })
    if (!res.ok) {
      const body = await res.json().catch(() => ({ error: 'Request failed' }))
      setError(body.error || `HTTP ${res.status}`)
      return
    }
    const order: OrderResponse = await res.json()
    setOrders(prev => [order, ...prev])
    fetchInventory()
  }

  return (
    <div style={{ maxWidth: 700, margin: '2rem auto', fontFamily: 'system-ui' }}>
      <h1>E-Commerce Orders</h1>

      <form onSubmit={placeOrder} style={{ marginBottom: '2rem' }}>
        <h2>Place Order</h2>
        <div style={{ display: 'flex', gap: '0.5rem', flexWrap: 'wrap' }}>
          <input
            placeholder="Customer ID"
            value={customerId}
            onChange={e => setCustomerId(e.target.value)}
            required
            aria-label="Customer ID"
          />
          <select value={sku} onChange={e => setSku(e.target.value)} aria-label="SKU">
            {SKUS.map(s => <option key={s} value={s}>{s}</option>)}
          </select>
          <input
            type="number"
            min={1}
            value={quantity}
            onChange={e => setQuantity(Number(e.target.value))}
            aria-label="Quantity"
            style={{ width: 60 }}
          />
          <button type="submit">Order</button>
        </div>
        {error && <p style={{ color: 'red' }}>{error}</p>}
      </form>

      <h2>Inventory</h2>
      <table style={{ width: '100%', borderCollapse: 'collapse' }}>
        <thead>
          <tr><th>SKU</th><th>Available</th></tr>
        </thead>
        <tbody>
          {inventory.map(item => (
            <tr key={item.sku}><td>{item.sku}</td><td>{item.quantity}</td></tr>
          ))}
        </tbody>
      </table>

      <h2>Recent Orders</h2>
      {orders.length === 0 ? <p>No orders yet.</p> : (
        <table style={{ width: '100%', borderCollapse: 'collapse' }}>
          <thead>
            <tr><th>ID</th><th>SKU</th><th>Qty</th><th>Status</th></tr>
          </thead>
          <tbody>
            {orders.map(o => (
              <tr key={o.id}>
                <td>{o.id.slice(0, 8)}…</td>
                <td>{o.sku}</td>
                <td>{o.quantity}</td>
                <td>{o.status}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </div>
  )
}
