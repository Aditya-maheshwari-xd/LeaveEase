package com.leaveease.service;

import com.leaveease.domain.Attendance;
import com.leaveease.domain.Employee;
import com.leaveease.domain.Holiday;
import com.leaveease.domain.LeaveRequest;
import com.leaveease.domain.LeaveRequest.Status;
import com.leaveease.domain.LeaveType;
import com.leaveease.repository.AttendanceRepository;
import com.leaveease.repository.EmployeeRepository;
import com.leaveease.repository.HolidayRepository;
import com.leaveease.repository.LeaveRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class LeaveService {

    /** Sick leave may be applied for after the fact, up to this many days back. */
    static final int SICK_LEAVE_BACKDATE_DAYS = 7;

    public record Balance(LeaveType type, int allowance, long used, long pending, long remaining) {
    }

    private final LeaveRequestRepository leaves;
    private final EmployeeRepository employees;
    private final HolidayRepository holidays;
    private final AttendanceRepository attendance;
    private final Clock clock;

    public LeaveService(LeaveRequestRepository leaves, EmployeeRepository employees,
                        HolidayRepository holidays, AttendanceRepository attendance, Clock clock) {
        this.leaves = leaves;
        this.employees = employees;
        this.holidays = holidays;
        this.attendance = attendance;
        this.clock = clock;
    }

    public LeaveRequest apply(Long employeeId, LeaveType type, LocalDate start, LocalDate end, String reason) {
        Employee employee = employee(employeeId);
        LocalDate today = LocalDate.now(clock);

        if (end.isBefore(start)) {
            throw ApiException.badRequest("End date cannot be before start date");
        }
        if (start.getYear() != end.getYear()) {
            throw ApiException.badRequest("Leave cannot span two calendar years; apply for each year separately");
        }
        LocalDate earliest = type == LeaveType.SICK ? today.minusDays(SICK_LEAVE_BACKDATE_DAYS) : today;
        if (start.isBefore(earliest)) {
            throw ApiException.badRequest(type == LeaveType.SICK
                    ? "Sick leave can be backdated by at most " + SICK_LEAVE_BACKDATE_DAYS + " days"
                    : "Leave cannot start in the past");
        }

        int days = WorkingDays.count(start, end, holidaySet(start, end));
        if (days == 0) {
            throw ApiException.badRequest("Selected dates contain only weekends or holidays");
        }

        if (!leaves.findOverlapping(employeeId, start, end).isEmpty()) {
            throw ApiException.conflict("You already have a pending or approved leave in these dates");
        }

        Balance balance = balance(employeeId, type, start.getYear());
        if (days > balance.remaining()) {
            throw ApiException.badRequest("Not enough " + type.name().toLowerCase() + " leave: requested "
                    + days + " day(s), " + balance.remaining() + " remaining");
        }

        return leaves.save(new LeaveRequest(employee, type, start, end, days, reason));
    }

    public LeaveRequest decide(Long managerId, Long requestId, Status decision, String comment) {
        Employee manager = employee(managerId);
        LeaveRequest request = leaves.findById(requestId).orElseThrow(() -> ApiException.notFound("Leave request"));

        if (!manager.isManagerOf(request.getEmployee())) {
            throw ApiException.forbidden("You can only approve requests from your own team");
        }
        try {
            request.decide(decision, manager, comment);
        } catch (IllegalStateException | IllegalArgumentException e) {
            throw ApiException.conflict(e.getMessage());
        }

        if (decision == Status.APPROVED) {
            markOnLeave(request);
        }
        return request;
    }

    public LeaveRequest cancel(Long employeeId, Long requestId) {
        LeaveRequest request = leaves.findById(requestId).orElseThrow(() -> ApiException.notFound("Leave request"));
        if (!request.getEmployee().getId().equals(employeeId)) {
            throw ApiException.forbidden("You can only cancel your own requests");
        }
        boolean wasApproved = request.getStatus() == Status.APPROVED;
        try {
            request.cancel(LocalDate.now(clock));
        } catch (IllegalStateException e) {
            throw ApiException.conflict(e.getMessage());
        }
        if (wasApproved) {
            clearOnLeave(request);
        }
        return request;
    }

    @Transactional(readOnly = true)
    public List<LeaveRequest> myRequests(Long employeeId) {
        return leaves.findByEmployeeIdOrderByStartDateDesc(employeeId);
    }

    @Transactional(readOnly = true)
    public List<LeaveRequest> pendingForTeam(Long managerId) {
        List<Long> team = employees.findByManagerId(managerId).stream().map(Employee::getId).toList();
        if (team.isEmpty()) {
            return List.of();
        }
        return leaves.findByEmployeeIdInAndStatusOrderByCreatedAt(team, Status.PENDING);
    }

    @Transactional(readOnly = true)
    public List<Balance> balances(Long employeeId, int year) {
        employee(employeeId);
        List<Balance> result = new ArrayList<>();
        for (LeaveType type : LeaveType.values()) {
            result.add(balance(employeeId, type, year));
        }
        return result;
    }

    Balance balance(Long employeeId, LeaveType type, int year) {
        LocalDate from = LocalDate.of(year, 1, 1);
        LocalDate to = LocalDate.of(year, 12, 31);
        long used = leaves.sumDaysInYear(employeeId, type, List.of(Status.APPROVED), from, to);
        long pending = leaves.sumDaysInYear(employeeId, type, List.of(Status.PENDING), from, to);
        long remaining = Math.max(0, type.annualAllowance() - used - pending);
        return new Balance(type, type.annualAllowance(), used, pending, remaining);
    }

    private void markOnLeave(LeaveRequest r) {
        Employee e = r.getEmployee();
        for (LocalDate d : WorkingDays.between(r.getStartDate(), r.getEndDate(), holidaySet(r.getStartDate(), r.getEndDate()))) {
            attendance.findByEmployeeIdAndDate(e.getId(), d).ifPresentOrElse(
                    a -> a.update(Attendance.Status.ON_LEAVE, null),
                    () -> attendance.save(new Attendance(e, d, Attendance.Status.ON_LEAVE, null)));
        }
    }

    private void clearOnLeave(LeaveRequest r) {
        attendance.findByEmployeeIdAndDateBetweenOrderByDate(r.getEmployee().getId(), r.getStartDate(), r.getEndDate())
                .stream()
                .filter(a -> a.getStatus() == Attendance.Status.ON_LEAVE)
                .forEach(attendance::delete);
    }

    private Set<LocalDate> holidaySet(LocalDate from, LocalDate to) {
        return holidays.findByDateBetweenOrderByDate(from, to).stream().map(Holiday::getDate).collect(Collectors.toSet());
    }

    private Employee employee(Long id) {
        return employees.findById(id).orElseThrow(() -> ApiException.notFound("Employee " + id));
    }
}
