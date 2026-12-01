import { useEffect, useState } from 'react'
import { api } from '../api'

export default function Balances() {
  const [balances, setBalances] = useState([])
  useEffect(() => { api.balance().then(setBalances) }, [])

  return (
    <section className="cards">
      {balances.map((b) => (
        <div key={b.type} className="card">
          <div className="muted">{b.type.toLowerCase()} leave</div>
          <div className="big">{b.remaining}<span className="muted"> / {b.allowance}</span></div>
          <div className="bar">
            <div className="used" style={{ width: `${(b.used / b.allowance) * 100}%` }} />
            <div className="pending" style={{ width: `${(b.pending / b.allowance) * 100}%` }} />
          </div>
          <div className="muted small">{b.used} used · {b.pending} pending</div>
        </div>
      ))}
    </section>
  )
}
