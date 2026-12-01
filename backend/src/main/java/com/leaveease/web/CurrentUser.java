package com.leaveease.web;

import com.leaveease.domain.Employee;
import com.leaveease.repository.EmployeeRepository;
import com.leaveease.service.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Resolves the logged-in employee from the X-Employee-Id header.
 * Kept deliberately simple for the demo; swap for Spring Security + JWT in production.
 */
@Component
public class CurrentUser {

    public static final String HEADER = "X-Employee-Id";

    private final EmployeeRepository employees;

    public CurrentUser(EmployeeRepository employees) {
        this.employees = employees;
    }

    public Employee resolve(Long id) {
        if (id == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Missing " + HEADER + " header");
        }
        return employees.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Unknown employee " + id));
    }

    public Employee requireManager(Long id) {
        Employee e = resolve(id);
        if (e.getRole() != Employee.Role.MANAGER) {
            throw ApiException.forbidden("Only managers can do this");
        }
        return e;
    }
}
