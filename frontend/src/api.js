let currentUserId = null

export function setUser(id) {
  currentUserId = id
}

async function request(method, path, body) {
  const res = await fetch(`/api${path}`, {
    method,
    headers: {
      'Content-Type': 'application/json',
      ...(currentUserId ? { 'X-Employee-Id': String(currentUserId) } : {}),
    },
    body: body ? JSON.stringify(body) : undefined,
  })
  const data = res.status === 204 ? null : await res.json().catch(() => null)
  if (!res.ok) throw new Error(data?.error || `Request failed (${res.status})`)
  return data
}

export const api = {
  employees: () => request('GET', '/employees'),
  holidays: (year) => request('GET', `/holidays?year=${year}`),
  balance: () => request('GET', '/leaves/balance'),
  myLeaves: () => request('GET', '/leaves/mine'),
  applyLeave: (body) => request('POST', '/leaves', body),
  cancelLeave: (id) => request('POST', `/leaves/${id}/cancel`),
  pending: () => request('GET', '/leaves/pending'),
  decide: (id, decision, comment) => request('POST', `/leaves/${id}/decision`, { decision, comment }),
  month: (month) => request('GET', `/attendance/month?month=${month}`),
  mark: (status, date) => request('POST', '/attendance', { status, date }),
  teamReport: (month) => request('GET', `/attendance/team-report?month=${month}`),
}
