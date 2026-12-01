import { useEffect, useState } from 'react'
import { api, setUser } from './api'
import Balances from './components/Balances'
import ApplyLeave from './components/ApplyLeave'
import MyLeaves from './components/MyLeaves'
import AttendanceCalendar from './components/AttendanceCalendar'
import Approvals from './components/Approvals'
import TeamReport from './components/TeamReport'

export default function App() {
  const [employees, setEmployees] = useState([])
  const [me, setMe] = useState(null)
  const [tab, setTab] = useState('leave')
  const [refreshKey, setRefreshKey] = useState(0)
  const [error, setError] = useState('')

  useEffect(() => {
    api.employees().then(setEmployees).catch((e) => setError(e.message))
  }, [])

  const refresh = () => setRefreshKey((k) => k + 1)

  if (!me) {
    return (
      <div className="login">
        <h1>LeaveEase</h1>
        <p className="muted">Leave and attendance, without the spreadsheets.</p>
        {error && <p className="error">{error}. Is the backend running on :8080?</p>}
        <div className="login-list">
          {employees.map((e) => (
            <button key={e.id} onClick={() => { setUser(e.id); setMe(e); setTab('leave') }}>
              <strong>{e.name}</strong>
              <span className={`badge ${e.role.toLowerCase()}`}>{e.role}</span>
            </button>
          ))}
        </div>
      </div>
    )
  }

  const isManager = me.role === 'MANAGER'
  const tabs = [
    ['leave', 'My leave'],
    ['attendance', 'Attendance'],
    ...(isManager ? [['approvals', 'Approvals'], ['team', 'Team report']] : []),
  ]

  return (
    <div className="app">
      <header>
        <h1>LeaveEase</h1>
        <nav>
          {tabs.map(([key, label]) => (
            <button key={key} className={tab === key ? 'active' : ''} onClick={() => setTab(key)}>{label}</button>
          ))}
        </nav>
        <div className="user">
          {me.name} <button className="link" onClick={() => { setUser(null); setMe(null) }}>Switch user</button>
        </div>
      </header>

      <main key={refreshKey}>
        {tab === 'leave' && (
          <>
            <Balances />
            <div className="grid">
              <ApplyLeave onApplied={refresh} />
              <MyLeaves onChange={refresh} />
            </div>
          </>
        )}
        {tab === 'attendance' && <AttendanceCalendar />}
        {tab === 'approvals' && <Approvals onChange={refresh} />}
        {tab === 'team' && <TeamReport />}
      </main>
    </div>
  )
}
