package com.projectd.nessfit.workout.dto;

import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record WorkoutPlanExerciseRequest(
        @NotNull UUID exerciseId,
        @NotNull @Min(1) @Max(100) Integer sets,
        @Min(1) @Max(1000) Integer reps,
        @Min(1) @Max(36000) Integer seconds
) {
}
