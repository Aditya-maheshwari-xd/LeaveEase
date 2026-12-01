package com.leaveease.web;

import com.leaveease.service.AttendanceService;
import com.leaveease.web.Dtos.AttendanceDto;
import com.leaveease.web.Dtos.MarkAttendance;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;
    private final CurrentUser currentUser;
    private final Clock clock;

    public AttendanceController(AttendanceService attendanceService, CurrentUser currentUser, Clock clock) {
        this.attendanceService = attendanceService;
        this.currentUser = currentUser;
        this.clock = clock;
    }

    @PostMapping
    public AttendanceDto mark(@RequestHeader(value = CurrentUser.HEADER, required = false) Long userId,
                              @Valid @RequestBody MarkAttendance body) {
        LocalDate date = body.date() != null ? body.date() : LocalDate.now(clock);
        return AttendanceDto.of(attendanceService.mark(currentUser.resolve(userId).getId(), date, body.status()));
    }

    /** month format: 2026-03 */
    @GetMapping("/month")
    public AttendanceService.MonthView month(@RequestHeader(value = CurrentUser.HEADER, required = false) Long userId,
                                            @RequestParam(required = false) YearMonth month) {
        return attendanceService.month(currentUser.resolve(userId).getId(), month != null ? month : YearMonth.now(clock));
    }

    @GetMapping("/team-report")
    public List<AttendanceService.TeamRow> team(@RequestHeader(value = CurrentUser.HEADER, required = false) Long userId,
                                                @RequestParam(required = false) YearMonth month) {
        return attendanceService.teamReport(currentUser.requireManager(userId).getId(),
                month != null ? month : YearMonth.now(clock));
    }
}
