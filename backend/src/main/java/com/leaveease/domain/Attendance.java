package com.leaveease.domain;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "attendance", uniqueConstraints = @UniqueConstraint(columnNames = {"employee_id", "date"}))
public class Attendance {

    public enum Status { PRESENT, WORK_FROM_HOME, ABSENT, ON_LEAVE }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id")
    private Employee employee;

    @Column(nullable = false)
    private LocalDate date;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    private LocalTime checkIn;

    protected Attendance() {
    }

    public Attendance(Employee employee, LocalDate date, Status status, LocalTime checkIn) {
        this.employee = employee;
        this.date = date;
        this.status = status;
        this.checkIn = checkIn;
    }

    public void update(Status status, LocalTime checkIn) {
        this.status = status;
        this.checkIn = checkIn;
    }

    public Long getId() { return id; }
    public Employee getEmployee() { return employee; }
    public LocalDate getDate() { return date; }
    public Status getStatus() { return status; }
    public LocalTime getCheckIn() { return checkIn; }
}
