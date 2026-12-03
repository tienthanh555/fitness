package com.projectd.nessfit.workout.dto;

import java.time.DayOfWeek;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record WorkoutDayRequest(
        @NotNull DayOfWeek dayOfWeek,
        boolean restDay,
        @Size(max = 100) String title,
        @Valid List<WorkoutPlanExerciseRequest> exercises
) {
}
