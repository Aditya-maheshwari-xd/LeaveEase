package com.leaveease.config;

import com.leaveease.domain.Employee;
import com.leaveease.domain.Holiday;
import com.leaveease.repository.EmployeeRepository;
import com.leaveease.repository.HolidayRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;

/** Adds a small demo team and the year's public holidays on first start. */
@Component
@ConditionalOnProperty(name = "app.seed-demo-data", havingValue = "true")
public class DemoDataSeeder implements CommandLineRunner {

    private final EmployeeRepository employees;
    private final HolidayRepository holidays;
    private final Clock clock;

    public DemoDataSeeder(EmployeeRepository employees, HolidayRepository holidays, Clock clock) {
        this.employees = employees;
        this.holidays = holidays;
        this.clock = clock;
    }

    @Override
    public void run(String... args) {
        if (employees.count() > 0) {
            return;
        }
        Employee priya = employees.save(new Employee("Priya Sharma", "priya@leaveease.dev", Employee.Role.MANAGER, null));
        employees.save(new Employee("Rahul Verma", "rahul@leaveease.dev", Employee.Role.EMPLOYEE, priya));
        employees.save(new Employee("Ananya Iyer", "ananya@leaveease.dev", Employee.Role.EMPLOYEE, priya));
        employees.save(new Employee("Karthik Nair", "karthik@leaveease.dev", Employee.Role.EMPLOYEE, priya));

        int y = LocalDate.now(clock).getYear();
        holidays.save(new Holiday(LocalDate.of(y, 1, 26), "Republic Day"));
        holidays.save(new Holiday(LocalDate.of(y, 5, 1), "Labour Day"));
        holidays.save(new Holiday(LocalDate.of(y, 8, 15), "Independence Day"));
        holidays.save(new Holiday(LocalDate.of(y, 10, 2), "Gandhi Jayanti"));
        holidays.save(new Holiday(LocalDate.of(y, 12, 25), "Christmas"));
    }
}
