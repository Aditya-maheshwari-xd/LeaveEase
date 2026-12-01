package com.leaveease.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "employees")
public class Employee {

    public enum Role { EMPLOYEE, MANAGER }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role = Role.EMPLOYEE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "manager_id")
    private Employee manager;

    protected Employee() {
    }

    public Employee(String name, String email, Role role, Employee manager) {
        this.name = name;
        this.email = email;
        this.role = role;
        this.manager = manager;
    }

    public boolean isManagerOf(Employee other) {
        return other.manager != null && other.manager.getId() != null && other.manager.getId().equals(id);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public Role getRole() { return role; }
    public Employee getManager() { return manager; }
}
