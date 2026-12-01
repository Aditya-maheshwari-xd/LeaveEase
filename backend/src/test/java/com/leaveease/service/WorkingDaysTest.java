package com.leaveease.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WorkingDaysTest {

    // 2026-03-02 is a Monday
    private static final LocalDate MON = LocalDate.of(2026, 3, 2);

    @Test
    void fullWeekCountsFiveDays() {
        assertThat(WorkingDays.count(MON, MON.plusDays(6), Set.of())).isEqualTo(5);
    }

    @Test
    void fridayToMondaySkipsWeekend() {
        assertThat(WorkingDays.count(MON.plusDays(4), MON.plusDays(7), Set.of())).isEqualTo(2);
    }

    @Test
    void weekendOnlyIsZero() {
        assertThat(WorkingDays.count(MON.plusDays(5), MON.plusDays(6), Set.of())).isZero();
    }

    @Test
    void holidaysAreSkipped() {
        Set<LocalDate> holidays = Set.of(MON.plusDays(2));
        assertThat(WorkingDays.count(MON, MON.plusDays(4), holidays)).isEqualTo(4);
    }

    @Test
    void singleDay() {
        assertThat(WorkingDays.count(MON, MON, Set.of())).isEqualTo(1);
    }

    @Test
    void endBeforeStartIsRejected() {
        assertThatThrownBy(() -> WorkingDays.count(MON, MON.minusDays(1), Set.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
