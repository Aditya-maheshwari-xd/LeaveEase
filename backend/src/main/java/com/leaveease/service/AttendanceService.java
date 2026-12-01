package com.leaveease.service;

import com.leaveease.domain.Attendance;
import com.leaveease.domain.Employee;
import com.leaveease.domain.Holiday;
import com.leaveease.repository.AttendanceRepository;
import com.leaveease.repository.EmployeeRepository;
import com.leaveease.repository.HolidayRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
public class AttendanceService {

    /** What the calendar shows for one day. */
    public enum DayStatus { PRESENT, WORK_FROM_HOME, ABSENT, ON_LEAVE, WEEKEND, HOLIDAY, NOT_MARKED, UPCOMING }

    public record Day(LocalDate date, DayStatus status, LocalTime checkIn, String note) {
    }

    public record MonthView(YearMonth month, List<Day> days, Map<DayStatus, Long> summary) {
    }

    public record TeamRow(Long employeeId, String name, Map<DayStatus, Long> summary) {
    }

    private final AttendanceRepository attendance;
    private final EmployeeRepository employees;
    private final HolidayRepository holidays;
    private final Clock clock;

    public AttendanceService(AttendanceRepository attendance, EmployeeRepository employees,
                             HolidayRepository holidays, Clock clock) {
        this.attendance = attendance;
        this.employees = employees;
        this.holidays = holidays;
        this.clock = clock;
    }

    /** Mark attendance for a day. Employees can only mark today or fix the last 3 days. */
    public Attendance mark(Long employeeId, LocalDate date, Attendance.Status status) {
        Employee employee = employees.findById(employeeId).orElseThrow(() -> ApiException.notFound("Employee"));
        LocalDate today = LocalDate.now(clock);

        if (status == Attendance.Status.ON_LEAVE) {
            throw ApiException.badRequest("ON_LEAVE is set automatically when leave is approved");
        }
        if (date.isAfter(today)) {
            throw ApiException.badRequest("Cannot mark attendance for a future date");
        }
        if (date.isBefore(today.minusDays(3))) {
            throw ApiException.badRequest("Attendance older than 3 days can only be changed by HR");
        }
        if (WorkingDays.isWeekend(date)) {
            throw ApiException.badRequest("Cannot mark attendance on a weekend");
        }
        if (!holidays.findByDateBetweenOrderByDate(date, date).isEmpty()) {
            throw ApiException.badRequest("Cannot mark attendance on a holiday");
        }

        LocalTime checkIn = status == Attendance.Status.ABSENT ? null
                : date.equals(today) ? LocalTime.now(clock).withSecond(0).withNano(0) : null;

        return attendance.findByEmployeeIdAndDate(employeeId, date)
                .map(existing -> {
                    if (existing.getStatus() == Attendance.Status.ON_LEAVE) {
                        throw ApiException.conflict("You are on approved leave that day. Cancel the leave first.");
                    }
                    existing.update(status, checkIn != null ? checkIn : existing.getCheckIn());
                    return existing;
                })
                .orElseGet(() -> attendance.save(new Attendance(employee, date, status, checkIn)));
    }

    @Transactional(readOnly = true)
    public MonthView month(Long employeeId, YearMonth month) {
        LocalDate from = month.atDay(1);
        LocalDate to = month.atEndOfMonth();
        Map<LocalDate, Attendance> marked = attendance.findByEmployeeIdAndDateBetweenOrderByDate(employeeId, from, to)
                .stream().collect(Collectors.toMap(Attendance::getDate, Function.identity()));
        Map<LocalDate, String> holidayNames = holidays.findByDateBetweenOrderByDate(from, to).stream()
                .collect(Collectors.toMap(Holiday::getDate, Holiday::getName));
        LocalDate today = LocalDate.now(clock);

        List<Day> days = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            days.add(dayFor(d, marked.get(d), holidayNames.get(d), today));
        }
        return new MonthView(month, days, summarise(days));
    }

    @Transactional(readOnly = true)
    public List<TeamRow> teamReport(Long managerId, YearMonth month) {
        return employees.findByManagerId(managerId).stream()
                .map(e -> new TeamRow(e.getId(), e.getName(), month(e.getId(), month).summary()))
                .toList();
    }

    static Day dayFor(LocalDate d, Attendance a, String holiday, LocalDate today) {
        if (a != null) {
            return new Day(d, DayStatus.valueOf(a.getStatus().name()), a.getCheckIn(), null);
        }
        if (holiday != null) {
            return new Day(d, DayStatus.HOLIDAY, null, holiday);
        }
        if (WorkingDays.isWeekend(d)) {
            return new Day(d, DayStatus.WEEKEND, null, null);
        }
        return new Day(d, d.isAfter(today) ? DayStatus.UPCOMING : DayStatus.NOT_MARKED, null, null);
    }

    static Map<DayStatus, Long> summarise(List<Day> days) {
        Map<DayStatus, Long> summary = new EnumMap<>(DayStatus.class);
        for (DayStatus s : DayStatus.values()) {
            summary.put(s, 0L);
        }
        days.forEach(d -> summary.merge(d.status(), 1L, Long::sum));
        return summary;
    }
}
