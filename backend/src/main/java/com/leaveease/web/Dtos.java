package com.leaveease.web;

import com.leaveease.domain.Attendance;
import com.leaveease.domain.Employee;
import com.leaveease.domain.LeaveRequest;
import com.leaveease.domain.LeaveType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

/** Request and response bodies. Entities are never returned directly. */
public final class Dtos {

    private Dtos() {
    }

    public record EmployeeDto(Long id, String name, String email, Employee.Role role, Long managerId) {
        static EmployeeDto of(Employee e) {
            return new EmployeeDto(e.getId(), e.getName(), e.getEmail(), e.getRole(),
                    e.getManager() == null ? null : e.getManager().getId());
        }
    }

    public record ApplyLeave(@NotNull LeaveType type,
                             @NotNull LocalDate startDate,
                             @NotNull LocalDate endDate,
                             @Size(max = 500) String reason) {
    }

    public record Decision(@NotNull LeaveRequest.Status decision, @Size(max = 255) String comment) {
    }

    public record LeaveDto(Long id, Long employeeId, String employeeName, LeaveType type,
                           LocalDate startDate, LocalDate endDate, int days, String reason,
                           LeaveRequest.Status status, String decidedBy, Instant decidedAt,
                           String managerComment, Instant createdAt) {
        static LeaveDto of(LeaveRequest r) {
            return new LeaveDto(r.getId(), r.getEmployee().getId(), r.getEmployee().getName(), r.getType(),
                    r.getStartDate(), r.getEndDate(), r.getDays(), r.getReason(), r.getStatus(),
                    r.getDecidedBy() == null ? null : r.getDecidedBy().getName(), r.getDecidedAt(),
                    r.getManagerComment(), r.getCreatedAt());
        }
    }

    public record MarkAttendance(LocalDate date, @NotNull Attendance.Status status) {
    }

    public record AttendanceDto(LocalDate date, Attendance.Status status, LocalTime checkIn) {
        static AttendanceDto of(Attendance a) {
            return new AttendanceDto(a.getDate(), a.getStatus(), a.getCheckIn());
        }
    }

    public record ErrorBody(int status, String error) {
    }
}
