package com.leaveease.repository;

import com.leaveease.domain.LeaveRequest;
import com.leaveease.domain.LeaveType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    List<LeaveRequest> findByEmployeeIdOrderByStartDateDesc(Long employeeId);

    List<LeaveRequest> findByEmployeeIdInAndStatusOrderByCreatedAt(Collection<Long> employeeIds, LeaveRequest.Status status);

    /** Pending or approved requests of this employee that overlap [start, end]. */
    @Query("""
            select r from LeaveRequest r
            where r.employee.id = :employeeId
              and r.status in (com.leaveease.domain.LeaveRequest.Status.PENDING,
                               com.leaveease.domain.LeaveRequest.Status.APPROVED)
              and r.startDate <= :end and r.endDate >= :start
            """)
    List<LeaveRequest> findOverlapping(@Param("employeeId") Long employeeId,
                                       @Param("start") LocalDate start,
                                       @Param("end") LocalDate end);

    /** Working days of this leave type taken in a year, counting only the given statuses. */
    @Query("""
            select coalesce(sum(r.days), 0) from LeaveRequest r
            where r.employee.id = :employeeId and r.type = :type
              and r.status in :statuses
              and r.startDate >= :yearStart and r.startDate <= :yearEnd
            """)
    long sumDaysInYear(@Param("employeeId") Long employeeId,
                      @Param("type") LeaveType type,
                      @Param("statuses") Collection<LeaveRequest.Status> statuses,
                      @Param("yearStart") LocalDate yearStart,
                      @Param("yearEnd") LocalDate yearEnd);
}
