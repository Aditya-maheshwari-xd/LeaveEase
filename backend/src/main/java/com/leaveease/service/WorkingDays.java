package com.leaveease.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Counts working days, skipping Saturdays, Sundays and company holidays. */
public final class WorkingDays {

    private WorkingDays() {
    }

    public static boolean isWeekend(LocalDate date) {
        DayOfWeek d = date.getDayOfWeek();
        return d == DayOfWeek.SATURDAY || d == DayOfWeek.SUNDAY;
    }

    public static boolean isWorkingDay(LocalDate date, Set<LocalDate> holidays) {
        return !isWeekend(date) && !holidays.contains(date);
    }

    public static List<LocalDate> between(LocalDate start, LocalDate end, Set<LocalDate> holidays) {
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("End date cannot be before start date");
        }
        List<LocalDate> days = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            if (isWorkingDay(d, holidays)) {
                days.add(d);
            }
        }
        return days;
    }

    public static int count(LocalDate start, LocalDate end, Set<LocalDate> holidays) {
        return between(start, end, holidays).size();
    }
}
