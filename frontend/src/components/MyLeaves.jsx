import { useEffect, useState } from 'react'
import { api } from '../api'

export const fmt = (d) => new Date(d).toLocaleDateString('en-IN', { day: 'numeric', month: 'short' })

export default function MyLeaves({ onChange }) {
  const [leaves, setLeaves] = useState([])
  const [error, setError] = useState('')
  useEffect(() => { api.myLeaves().then(setLeaves) }, [])

  async function cancel(id) {
    try {
      await api.cancelLeave(id)
      onChange()
    } catch (e) {
      setError(e.message)
    }
  }

  return (
    <section className="panel">
      <h2>My requests</h2>
      {error && <p className="error">{error}</p>}
      {leaves.length === 0 ? <p className="muted">No leave requests yet.</p> : (
        <table>
          <thead><tr><th>Dates</th><th>Type</th><th>Days</th><th>Status</th><th /></tr></thead>
          <tbody>
            {leaves.map((l) => (
              <tr key={l.id}>
                <td>{fmt(l.startDate)}{l.endDate !== l.startDate && ` – ${fmt(l.endDate)}`}</td>
                <td>{l.type.toLowerCase()}</td>
                <td>{l.days}</td>
                <td>
                  <span className={`status ${l.status.toLowerCase()}`}>{l.status.toLowerCase()}</span>
                  {l.managerComment && <div className="muted small">“{l.managerComment}”</div>}
                </td>
                <td>
                  {(l.status === 'PENDING' || (l.status === 'APPROVED' && new Date(l.startDate) > new Date())) && (
                    <button className="link" onClick={() => cancel(l.id)}>Cancel</button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  )
}
