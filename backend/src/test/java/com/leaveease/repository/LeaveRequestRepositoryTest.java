package com.leaveease.repository;

import com.leaveease.domain.Employee;
import com.leaveease.domain.LeaveRequest;
import com.leaveease.domain.LeaveRequest.Status;
import com.leaveease.domain.LeaveType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class LeaveRequestRepositoryTest {

    @Autowired EmployeeRepository employees;
    @Autowired LeaveRequestRepository leaves;

    Employee rahul;

    @BeforeEach
    void setUp() {
        rahul = employees.save(new Employee("Rahul", "rahul@x.dev", Employee.Role.EMPLOYEE, null));
    }

    private LeaveRequest save(LocalDate start, LocalDate end, int days, Status status) {
        LeaveRequest r = new LeaveRequest(rahul, LeaveType.CASUAL, start, end, days, null);
        if (status == Status.CANCELLED) {
            r.cancel(start);
        }
        return leaves.save(r);
    }

    @Test
    void findsOverlapAtBothEdges() {
        save(LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 12), 3, Status.PENDING);

        assertThat(leaves.findOverlapping(rahul.getId(), LocalDate.of(2026, 3, 12), LocalDate.of(2026, 3, 13))).hasSize(1);
        assertThat(leaves.findOverlapping(rahul.getId(), LocalDate.of(2026, 3, 8), LocalDate.of(2026, 3, 10))).hasSize(1);
        assertThat(leaves.findOverlapping(rahul.getId(), LocalDate.of(2026, 3, 13), LocalDate.of(2026, 3, 14))).isEmpty();
    }

    @Test
    void cancelledLeaveDoesNotBlockNewRequests() {
        save(LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 12), 3, Status.CANCELLED);
        assertThat(leaves.findOverlapping(rahul.getId(), LocalDate.of(2026, 3, 11), LocalDate.of(2026, 3, 11))).isEmpty();
    }

    @Test
    void sumsDaysOnlyForRequestedStatusesAndYear() {
        save(LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 12), 3, Status.PENDING);
        save(LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 2), 2, Status.PENDING);
        save(LocalDate.of(2025, 4, 1), LocalDate.of(2025, 4, 2), 2, Status.PENDING);

        long pending = leaves.sumDaysInYear(rahul.getId(), LeaveType.CASUAL, List.of(Status.PENDING),
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));
        long approved = leaves.sumDaysInYear(rahul.getId(), LeaveType.CASUAL, List.of(Status.APPROVED),
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));

        assertThat(pending).isEqualTo(5);
        assertThat(approved).isZero();
    }
}
