import { afterEach, describe, expect, it, vi } from 'vitest'
import { localDate, localMonth } from './dates'

// npm test runs with TZ=Asia/Kolkata (UTC+5:30), see package.json.
describe('local date helpers (IST)', () => {
  afterEach(() => vi.useRealTimers())

  it('uses the local day just after midnight, when UTC is still on the previous day', () => {
    vi.useFakeTimers()
    vi.setSystemTime(new Date('2026-03-10T19:00:00Z')) // 00:30 IST on 11 March
    expect(new Date().toISOString().slice(0, 10)).toBe('2026-03-10')
    expect(localDate()).toBe('2026-03-11')
  })

  it('switches month at local midnight', () => {
    vi.useFakeTimers()
    vi.setSystemTime(new Date('2026-03-31T20:00:00Z')) // 01:30 IST on 1 April
    expect(localMonth()).toBe('2026-04')
  })

  it('switches year at local midnight', () => {
    expect(localDate(new Date('2026-12-31T18:45:00Z'))).toBe('2027-01-01') // 00:15 IST
  })

  it('pads single-digit months and days', () => {
    expect(localDate(new Date(2026, 0, 5))).toBe('2026-01-05')
    expect(localMonth(new Date(2026, 8, 30))).toBe('2026-09')
  })

  it('keeps the same day later in the day', () => {
    expect(localDate(new Date('2026-03-11T12:00:00Z'))).toBe('2026-03-11') // 17:30 IST
  })
})
