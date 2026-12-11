# LeaveEase – Employee Leave and Attendance Manager

A web app for a small team: employees apply for leave and mark daily attendance, and managers approve or reject requests from their own dashboard.

**Stack:** Java 17 · Spring Boot 3 · Spring Data JPA · PostgreSQL · React 18 (Vite) · JUnit 5 + Mockito

## Features

**Employees**
- Apply for casual, sick or earned leave. Only working days are counted (weekends and company holidays are skipped).
- See leave balances per type: allowance, used, pending and remaining.
- Cancel a pending request, or approved leave that hasn't started yet.
- Mark attendance for today (Present / WFH / Absent) and see a monthly calendar.

**Managers**
- See pending requests from their own team and approve or reject them with a comment.
- Approved leave automatically shows up as *On leave* in the employee's attendance.
- Monthly team attendance report, with days that weren't marked highlighted.

## Business rules (and the edge cases they cover)

| Rule | Where |
|---|---|
| Leave days = working days only (no weekends, no holidays) | `WorkingDays` |
| Request covering only a weekend/holiday is rejected | `LeaveService.apply` |
| No overlapping pending/approved leave for the same employee | `LeaveRequestRepository.findOverlapping` |
| Can't request more days than the remaining balance (pending days are held) | `LeaveService.balance` |
| Leave can't start in the past; sick leave can be backdated up to 7 days | `LeaveService.apply` |
| Leave can't span two calendar years (balances are per year) | `LeaveService.apply` |
| Only the employee's own manager can approve, and only once | `LeaveService.decide`, `LeaveRequest.decide` |
| Approved leave can only be cancelled before its first day, judged in the company time zone | `LeaveRequest.cancel` |
| Attendance can't be marked for future dates, weekends, holidays, or days on approved leave | `AttendanceService.mark` |

Annual allowances: casual 12, sick 10, earned 15 (see `LeaveType`).

## Architecture

```
React (Vite)  ──/api──►  Controller  ──►  Service  ──►  Repository (Spring Data JPA)  ──►  PostgreSQL
                          (DTOs,          (business       (derived queries +
                           validation)     rules)          JPQL for overlap/balance)
```

```
backend/src/main/java/com/leaveease/
  domain/       JPA entities: Employee, LeaveRequest, Attendance, Holiday
  repository/   Spring Data repositories
  service/      LeaveService, AttendanceService, WorkingDays
  web/          REST controllers, DTOs, error handler
  config/       Clock, CORS, demo data
frontend/src/
  components/   Balances, ApplyLeave, MyLeaves, AttendanceCalendar, Approvals, TeamReport
```

A `java.time.Clock` bean is injected into the services, so tests can pin "today" to a fixed date.

## REST API

All endpoints take the logged-in user in the `X-Employee-Id` header (a simple stand-in for real authentication).

| Method | Path | Who |
|---|---|---|
| GET | `/api/employees` | anyone (demo login list) |
| GET | `/api/me` | anyone |
| POST | `/api/leaves` | employee – apply |
| GET | `/api/leaves/mine` | employee |
| GET | `/api/leaves/balance?year=2026` | employee |
| POST | `/api/leaves/{id}/cancel` | employee |
| GET | `/api/leaves/pending` | manager |
| POST | `/api/leaves/{id}/decision` | manager – `{"decision": "APPROVED", "comment": "..."}` |
| POST | `/api/attendance` | employee – `{"status": "PRESENT"}` |
| GET | `/api/attendance/month?month=2026-03` | employee |
| GET | `/api/attendance/team-report?month=2026-03` | manager |
| GET | `/api/holidays?year=2026` | anyone |

Errors come back as `{"status": 400, "error": "Not enough casual leave: requested 3 day(s), 2 remaining"}`.

## Running locally

```bash
# 1. Database
docker compose up -d

# 2. Backend (http://localhost:8080)
cd backend
mvn spring-boot:run

# 3. Frontend (http://localhost:5173)
cd frontend
npm install
npm run dev
```

On first start the backend seeds a demo team (manager **Priya Sharma** with three reports) and this year's public holidays. Pick a user on the login screen.

## Tests

```bash
cd backend
mvn test
```

- `WorkingDaysTest` – weekends, holidays, single day, invalid ranges
- `LeaveServiceTest` – balance checks, overlap, backdating, cross-year, approval permissions, double decisions (Mockito, fixed clock)
- `LeaveRequestRepositoryTest` – overlap query edges and balance sums against H2

```bash
cd frontend
npm test
```

- `dates.test.js` – "today" and the current month use the browser's local date, not UTC (checked in IST around midnight)

## Possible improvements
- Replace the header-based user with Spring Security + JWT
- Email the manager when a request is raised
- Half-day leave
- Carry forward unused earned leave to next year
