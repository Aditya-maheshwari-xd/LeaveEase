import { useState } from 'react'
import { api } from '../api'
import { localDate } from '../dates'

export default function ApplyLeave({ onApplied }) {
  const today = localDate()
  const [form, setForm] = useState({ type: 'CASUAL', startDate: today, endDate: today, reason: '' })
  const [msg, setMsg] = useState(null)
  const [busy, setBusy] = useState(false)

  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value })

  async function submit(e) {
    e.preventDefault()
    setBusy(true)
    setMsg(null)
    try {
      const r = await api.applyLeave(form)
      setMsg({ ok: true, text: `Applied for ${r.days} working day(s). Waiting for approval.` })
      setTimeout(onApplied, 1200)
    } catch (err) {
      setMsg({ ok: false, text: err.message })
    } finally {
      setBusy(false)
    }
  }

  return (
    <form className="panel" onSubmit={submit}>
      <h2>Apply for leave</h2>
      <label>Type
        <select value={form.type} onChange={set('type')}>
          <option value="CASUAL">Casual</option>
          <option value="SICK">Sick</option>
          <option value="EARNED">Earned</option>
        </select>
      </label>
      <div className="row">
        <label>From<input type="date" value={form.startDate} onChange={set('startDate')} required /></label>
        <label>To<input type="date" value={form.endDate} min={form.startDate} onChange={set('endDate')} required /></label>
      </div>
      <label>Reason<textarea rows="3" maxLength="500" value={form.reason} onChange={set('reason')} /></label>
      <button type="submit" disabled={busy}>{busy ? 'Applying…' : 'Apply'}</button>
      {msg && <p className={msg.ok ? 'success' : 'error'}>{msg.text}</p>}
      <p className="muted small">Weekends and holidays are not counted.</p>
    </form>
  )
}
