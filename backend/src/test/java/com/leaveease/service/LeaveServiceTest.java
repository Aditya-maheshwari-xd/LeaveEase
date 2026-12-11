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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class LeaveServiceTest {

    // "Today" is Monday 2026-03-02
    private static final LocalDate TODAY = LocalDate.of(2026, 3, 2);

    @Mock LeaveRequestRepository leaves;
    @Mock EmployeeRepository employees;
    @Mock HolidayRepository holidays;
    @Mock AttendanceRepository attendance;

    LeaveService service;
    Employee manager;
    Employee rahul;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(TODAY.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneId.of("UTC"));
        service = new LeaveService(leaves, employees, holidays, attendance, clock);

        manager = new Employee("Priya", "priya@x.dev", Employee.Role.MANAGER, null);
        manager.setId(1L);
        rahul = new Employee("Rahul", "rahul@x.dev", Employee.Role.EMPLOYEE, manager);
        rahul.setId(2L);

        when(employees.findById(1L)).thenReturn(Optional.of(manager));
        when(employees.findById(2L)).thenReturn(Optional.of(rahul));
        when(holidays.findByDateBetweenOrderByDate(any(), any())).thenReturn(List.of());
        when(leaves.findOverlapping(anyLong(), any(), any())).thenReturn(List.of());
        when(leaves.sumDaysInYear(anyLong(), any(), any(), any(), any())).thenReturn(0L);
        when(leaves.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void applyCountsOnlyWorkingDays() {
        // Thu 5 Mar to Tue 10 Mar = Thu, Fri, Mon, Tue
        LeaveRequest r = service.apply(2L, LeaveType.CASUAL, TODAY.plusDays(3), TODAY.plusDays(8), "Family function");
        assertThat(r.getDays()).isEqualTo(4);
        assertThat(r.getStatus()).isEqualTo(Status.PENDING);
    }

    @Test
    void applySkipsHolidays() {
        when(holidays.findByDateBetweenOrderByDate(any(), any()))
                .thenReturn(List.of(new Holiday(TODAY.plusDays(3), "Festival")));
        LeaveRequest r = service.apply(2L, LeaveType.CASUAL, TODAY.plusDays(3), TODAY.plusDays(4), null);
        assertThat(r.getDays()).isEqualTo(1);
    }

    @Test
    void weekendOnlyRequestIsRejected() {
        assertThatThrownBy(() -> service.apply(2L, LeaveType.CASUAL, TODAY.plusDays(5), TODAY.plusDays(6), null))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("only weekends");
    }

    @Test
    void overlappingLeaveIsRejected() {
        LeaveRequest existing = new LeaveRequest(rahul, LeaveType.CASUAL, TODAY.plusDays(1), TODAY.plusDays(2), 2, null);
        when(leaves.findOverlapping(eq(2L), any(), any())).thenReturn(List.of(existing));

        assertThatThrownBy(() -> service.apply(2L, LeaveType.SICK, TODAY.plusDays(2), TODAY.plusDays(3), null))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void insufficientBalanceIsRejected() {
        when(leaves.sumDaysInYear(eq(2L), eq(LeaveType.CASUAL), any(), any(), any())).thenReturn(5L);
        // 12 casual days a year, 5 used + 5 pending (same mock) = 2 remaining, asking for 3
        assertThatThrownBy(() -> service.apply(2L, LeaveType.CASUAL, TODAY.plusDays(1), TODAY.plusDays(3), null))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Not enough casual leave");
    }

    @Test
    void casualLeaveCannotStartInThePast() {
        assertThatThrownBy(() -> service.apply(2L, LeaveType.CASUAL, TODAY.minusDays(1), TODAY, null))
                .hasMessageContaining("past");
    }

    @Test
    void sickLeaveCanBeBackdatedAWeek() {
        LeaveRequest r = service.apply(2L, LeaveType.SICK, TODAY.minusDays(4), TODAY.minusDays(4), "Fever");
        assertThat(r.getDays()).isEqualTo(1);
    }

    @Test
    void leaveAcrossYearsIsRejected() {
        assertThatThrownBy(() -> service.apply(2L, LeaveType.EARNED,
                LocalDate.of(2026, 12, 30), LocalDate.of(2027, 1, 2), null))
                .hasMessageContaining("two calendar years");
    }

    @Test
    void managerApprovesTeamMemberAndAttendanceIsMarked() {
        LeaveRequest r = new LeaveRequest(rahul, LeaveType.CASUAL, TODAY.plusDays(1), TODAY.plusDays(2), 2, null);
        when(leaves.findById(10L)).thenReturn(Optional.of(r));
        when(attendance.findByEmployeeIdAndDate(anyLong(), any())).thenReturn(Optional.empty());

        service.decide(1L, 10L, Status.APPROVED, "Enjoy");

        assertThat(r.getStatus()).isEqualTo(Status.APPROVED);
        assertThat(r.getDecidedBy()).isEqualTo(manager);
        verify(attendance, times(2)).save(any());
    }

    @Test
    void employeeCannotApproveOwnRequest() {
        LeaveRequest r = new LeaveRequest(rahul, LeaveType.CASUAL, TODAY.plusDays(1), TODAY.plusDays(1), 1, null);
        when(leaves.findById(10L)).thenReturn(Optional.of(r));

        assertThatThrownBy(() -> service.decide(2L, 10L, Status.APPROVED, null))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void alreadyDecidedRequestCannotBeDecidedAgain() {
        LeaveRequest r = new LeaveRequest(rahul, LeaveType.CASUAL, TODAY.plusDays(1), TODAY.plusDays(1), 1, null);
        r.decide(Status.REJECTED, manager, "Busy week");
        when(leaves.findById(10L)).thenReturn(Optional.of(r));

        assertThatThrownBy(() -> service.decide(1L, 10L, Status.APPROVED, null))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("pending");
    }

    @Test
    void approvedFutureLeaveCanBeCancelledAndAttendanceIsCleared() {
        LeaveRequest r = new LeaveRequest(rahul, LeaveType.CASUAL, TODAY.plusDays(1), TODAY.plusDays(2), 2, null);
        r.setId(10L);
        r.decide(Status.APPROVED, manager, null);
        when(leaves.findById(10L)).thenReturn(Optional.of(r));
        Attendance onLeave = new Attendance(rahul, TODAY.plusDays(1), Attendance.Status.ON_LEAVE, null);
        when(attendance.findByEmployeeIdAndDateBetweenOrderByDate(eq(2L), any(), any())).thenReturn(List.of(onLeave));

        service.cancel(2L, 10L);

        assertThat(r.getStatus()).isEqualTo(Status.CANCELLED);
        verify(attendance).delete(onLeave);
    }

    @Test
    void approvedLeaveThatStartsTodayCannotBeCancelled() {
        LeaveRequest r = new LeaveRequest(rahul, LeaveType.CASUAL, TODAY, TODAY.plusDays(1), 2, null);
        r.decide(Status.APPROVED, manager, null);
        when(leaves.findById(10L)).thenReturn(Optional.of(r));

        assertThatThrownBy(() -> service.cancel(2L, 10L))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("already started");
        assertThat(r.getStatus()).isEqualTo(Status.APPROVED);
    }

    @Test
    void cancelUsesTheCompanyTimeZoneNotTheServers() {
        // 00:30 on Mon 2 Mar in India is still Sun 1 Mar 19:00 in UTC, where many servers run.
        ZoneId india = ZoneId.of("Asia/Kolkata");
        Clock clock = Clock.fixed(TODAY.atTime(0, 30).atZone(india).toInstant(), india);
        LeaveService indiaService = new LeaveService(leaves, employees, holidays, attendance, clock);

        LeaveRequest r = new LeaveRequest(rahul, LeaveType.CASUAL, TODAY, TODAY, 1, null);
        r.decide(Status.APPROVED, manager, null);
        when(leaves.findById(10L)).thenReturn(Optional.of(r));

        // The leave has already started in India, so it must not be cancellable.
        assertThatThrownBy(() -> indiaService.cancel(2L, 10L))
                .hasMessageContaining("already started");
    }

    @Test
    void employeeCannotCancelSomeoneElsesRequest() {
        LeaveRequest r = new LeaveRequest(manager, LeaveType.CASUAL, TODAY.plusDays(1), TODAY.plusDays(1), 1, null);
        when(leaves.findById(10L)).thenReturn(Optional.of(r));

        assertThatThrownBy(() -> service.cancel(2L, 10L))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void balanceSubtractsApprovedAndPending() {
        when(leaves.sumDaysInYear(eq(2L), eq(LeaveType.EARNED), eq(List.of(Status.APPROVED)), any(), any())).thenReturn(4L);
        when(leaves.sumDaysInYear(eq(2L), eq(LeaveType.EARNED), eq(List.of(Status.PENDING)), any(), any())).thenReturn(3L);

        LeaveService.Balance b = service.balance(2L, LeaveType.EARNED, 2026);

        assertThat(b.allowance()).isEqualTo(15);
        assertThat(b.used()).isEqualTo(4);
        assertThat(b.pending()).isEqualTo(3);
        assertThat(b.remaining()).isEqualTo(8);
    }
}
