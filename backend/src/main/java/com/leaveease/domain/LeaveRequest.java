package com.leaveease.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "leave_requests", indexes = @Index(columnList = "employee_id, startDate"))
public class LeaveRequest {

    public enum Status { PENDING, APPROVED, REJECTED, CANCELLED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id")
    private Employee employee;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LeaveType type;

    @Column(nullable = false)
    private LocalDate startDate;

    @Column(nullable = false)
    private LocalDate endDate;

    /** Working days only: weekends and holidays are not counted. */
    @Column(nullable = false)
    private int days;

    @Column(length = 500)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.PENDING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decided_by")
    private Employee decidedBy;

    private Instant decidedAt;

    private String managerComment;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected LeaveRequest() {
    }

    public LeaveRequest(Employee employee, LeaveType type, LocalDate startDate, LocalDate endDate, int days, String reason) {
        this.employee = employee;
        this.type = type;
        this.startDate = startDate;
        this.endDate = endDate;
        this.days = days;
        this.reason = reason;
    }

    public void decide(Status decision, Employee manager, String comment) {
        if (status != Status.PENDING) {
            throw new IllegalStateException("Only pending requests can be approved or rejected");
        }
        if (decision != Status.APPROVED && decision != Status.REJECTED) {
            throw new IllegalArgumentException("Decision must be APPROVED or REJECTED");
        }
        this.status = decision;
        this.decidedBy = manager;
        this.decidedAt = Instant.now();
        this.managerComment = comment;
    }

    /**
     * @param today the current date in the company's time zone, taken from the injected clock
     *              (not the server's own time zone)
     */
    public void cancel(LocalDate today) {
        if (status == Status.REJECTED || status == Status.CANCELLED) {
            throw new IllegalStateException("Request is already " + status.name().toLowerCase());
        }
        if (status == Status.APPROVED && !startDate.isAfter(today)) {
            throw new IllegalStateException("Approved leave that has already started cannot be cancelled");
        }
        this.status = Status.CANCELLED;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Employee getEmployee() { return employee; }
    public LeaveType getType() { return type; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public int getDays() { return days; }
    public String getReason() { return reason; }
    public Status getStatus() { return status; }
    public Employee getDecidedBy() { return decidedBy; }
    public Instant getDecidedAt() { return decidedAt; }
    public String getManagerComment() { return managerComment; }
    public Instant getCreatedAt() { return createdAt; }
}
