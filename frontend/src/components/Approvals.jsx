import { useEffect, useState } from 'react'
import { api } from '../api'
import { fmt } from './MyLeaves'

export default function Approvals({ onChange }) {
  const [pending, setPending] = useState([])
  const [comments, setComments] = useState({})
  const [error, setError] = useState('')
  useEffect(() => { api.pending().then(setPending) }, [])

  async function decide(id, decision) {
    try {
      await api.decide(id, decision, comments[id] || null)
      onChange()
    } catch (e) {
      setError(e.message)
    }
  }

  return (
    <section className="panel">
      <h2>Pending approvals</h2>
      {error && <p className="error">{error}</p>}
      {pending.length === 0 ? <p className="muted">Nothing to approve. 🎉</p> : pending.map((r) => (
        <div key={r.id} className="approval">
          <div>
            <strong>{r.employeeName}</strong> · {r.type.toLowerCase()} · {r.days} day(s)
            <div className="muted">{fmt(r.startDate)}{r.endDate !== r.startDate && ` – ${fmt(r.endDate)}`}{r.reason && ` — ${r.reason}`}</div>
          </div>
          <input placeholder="Comment (optional)" value={comments[r.id] || ''}
                 onChange={(e) => setComments({ ...comments, [r.id]: e.target.value })} />
          <button onClick={() => decide(r.id, 'APPROVED')}>Approve</button>
          <button className="secondary" onClick={() => decide(r.id, 'REJECTED')}>Reject</button>
        </div>
      ))}
    </section>
  )
}
