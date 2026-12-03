package com.projectd.nessfit.workout.dto;

import java.time.LocalDate;
import java.util.UUID;

public record WorkoutCalendarDayResponse(
        LocalDate date,
        String dayOfWeek,
        boolean restDay,
        boolean planned,
        String title,
        UUID planId,
        boolean completed
) {
}
