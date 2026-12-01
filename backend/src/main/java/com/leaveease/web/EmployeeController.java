package com.leaveease.web;

import com.leaveease.domain.Holiday;
import com.leaveease.repository.EmployeeRepository;
import com.leaveease.repository.HolidayRepository;
import com.leaveease.web.Dtos.EmployeeDto;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
public class EmployeeController {

    private final EmployeeRepository employees;
    private final HolidayRepository holidays;
    private final CurrentUser currentUser;

    public EmployeeController(EmployeeRepository employees, HolidayRepository holidays, CurrentUser currentUser) {
        this.employees = employees;
        this.holidays = holidays;
        this.currentUser = currentUser;
    }

    /** Used by the demo login screen. */
    @GetMapping("/employees")
    public List<EmployeeDto> all() {
        return employees.findAll().stream().map(EmployeeDto::of).toList();
    }

    @GetMapping("/me")
    public EmployeeDto me(@RequestHeader(value = CurrentUser.HEADER, required = false) Long userId) {
        return EmployeeDto.of(currentUser.resolve(userId));
    }

    @GetMapping("/team")
    public List<EmployeeDto> team(@RequestHeader(value = CurrentUser.HEADER, required = false) Long userId) {
        return employees.findByManagerId(currentUser.requireManager(userId).getId()).stream()
                .map(EmployeeDto::of).toList();
    }

    @GetMapping("/holidays")
    public List<Holiday> holidays(@RequestParam int year) {
        return holidays.findByDateBetweenOrderByDate(LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
    }
}
