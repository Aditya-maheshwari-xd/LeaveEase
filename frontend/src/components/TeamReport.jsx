import { useEffect, useState } from 'react'
import { api } from '../api'
import { localMonth } from '../dates'

export default function TeamReport() {
  const [month, setMonth] = useState(localMonth())
  const [rows, setRows] = useState([])
  useEffect(() => { api.teamReport(month).then(setRows) }, [month])

  return (
    <section className="panel">
      <div className="cal-head">
        <h2>Team attendance</h2>
        <input type="month" value={month} onChange={(e) => setMonth(e.target.value)} />
      </div>
      <table>
        <thead>
          <tr><th>Employee</th><th>Present</th><th>WFH</th><th>On leave</th><th>Absent</th><th>Not marked</th></tr>
        </thead>
        <tbody>
          {rows.map((r) => (
            <tr key={r.employeeId}>
              <td>{r.name}</td>
              <td>{r.summary.PRESENT}</td>
              <td>{r.summary.WORK_FROM_HOME}</td>
              <td>{r.summary.ON_LEAVE}</td>
              <td>{r.summary.ABSENT}</td>
              <td className={r.summary.NOT_MARKED > 2 ? 'warn' : ''}>{r.summary.NOT_MARKED}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </section>
  )
}
