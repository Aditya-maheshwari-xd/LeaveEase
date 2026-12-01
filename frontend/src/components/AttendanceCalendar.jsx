import { useEffect, useState } from 'react'
import { api } from '../api'

const LABEL = {
  PRESENT: 'Present', WORK_FROM_HOME: 'WFH', ABSENT: 'Absent', ON_LEAVE: 'Leave',
  WEEKEND: '', HOLIDAY: 'Holiday', NOT_MARKED: 'Not marked', UPCOMING: '',
}

const thisMonth = () => new Date().toISOString().slice(0, 7)

function shift(month, by) {
  const [y, m] = month.split('-').map(Number)
  const d = new Date(y, m - 1 + by, 1)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`
}

export default function AttendanceCalendar() {
  const [month, setMonth] = useState(thisMonth())
  const [view, setView] = useState(null)
  const [error, setError] = useState('')

  const load = () => api.month(month).then(setView).catch((e) => setError(e.message))
  useEffect(() => { load() }, [month])

  async function mark(status, date) {
    setError('')
    try {
      await api.mark(status, date)
      load()
    } catch (e) {
      setError(e.message)
    }
  }

  if (!view) return null
  const firstWeekday = (new Date(view.days[0].date).getDay() + 6) % 7 // Monday first
  const today = new Date().toISOString().slice(0, 10)

  return (
    <section className="panel">
      <div className="cal-head">
        <button onClick={() => setMonth(shift(month, -1))}>‹</button>
        <h2>{new Date(`${month}-01`).toLocaleDateString('en-IN', { month: 'long', year: 'numeric' })}</h2>
        <button onClick={() => setMonth(shift(month, 1))} disabled={month >= thisMonth()}>›</button>
        {month === thisMonth() && (
          <div className="mark-today">
            Today:
            <button onClick={() => mark('PRESENT')}>Present</button>
            <button onClick={() => mark('WORK_FROM_HOME')}>WFH</button>
            <button className="secondary" onClick={() => mark('ABSENT')}>Absent</button>
          </div>
        )}
      </div>
      {error && <p className="error">{error}</p>}

      <div className="calendar">
        {['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'].map((d) => <div key={d} className="dow">{d}</div>)}
        {Array.from({ length: firstWeekday }).map((_, i) => <div key={`pad${i}`} />)}
        {view.days.map((d) => (
          <div key={d.date} className={`day ${d.status.toLowerCase()} ${d.date === today ? 'today' : ''}`}
               title={d.note || ''}>
            <div className="num">{Number(d.date.slice(8))}</div>
            <div className="small">{d.note || LABEL[d.status]}</div>
            {d.checkIn && <div className="small muted">{d.checkIn.slice(0, 5)}</div>}
          </div>
        ))}
      </div>

      <div className="summary">
        {['PRESENT', 'WORK_FROM_HOME', 'ON_LEAVE', 'ABSENT', 'NOT_MARKED'].map((s) => (
          <span key={s}><i className={`dot ${s.toLowerCase()}`} />{LABEL[s]}: <strong>{view.summary[s]}</strong></span>
        ))}
      </div>
    </section>
  )
}
