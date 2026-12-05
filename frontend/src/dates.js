// Date helpers that use the browser's local calendar day.
// Date.toISOString() is in UTC, so in India (UTC+5:30) it still returns
// yesterday's date between midnight and 5:30 AM.

const pad = (n) => String(n).padStart(2, '0')

/** Local date as YYYY-MM-DD, the format the API and <input type="date"> use. */
export function localDate(d = new Date()) {
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

/** Local month as YYYY-MM. */
export function localMonth(d = new Date()) {
  return localDate(d).slice(0, 7)
}
