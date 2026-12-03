package com.projectd.nessfit.workout.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.projectd.nessfit.workout.domain.WorkoutPlanStatus;

public record WorkoutPlanRequest(
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Size(max = 100) String goal,
        @Size(max = 2000) String description,
        @NotNull WorkoutPlanStatus status,
        @NotEmpty @Size(max = 7) List<@Valid WorkoutDayRequest> days
) {
}
