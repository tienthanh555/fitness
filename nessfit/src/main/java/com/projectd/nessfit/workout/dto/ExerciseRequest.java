package com.projectd.nessfit.workout.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.projectd.nessfit.workout.domain.Difficulty;
import com.projectd.nessfit.workout.domain.Equipment;
import com.projectd.nessfit.workout.domain.MuscleGroup;
import com.projectd.nessfit.workout.domain.TrackingType;

public record ExerciseRequest(
        @NotBlank @Size(max = 150) String name,
        @NotNull MuscleGroup muscleGroup,
        @NotNull Equipment equipment,
        @NotNull Difficulty difficulty,
        @NotNull TrackingType trackingType,
        @NotEmpty List<@NotBlank @Size(max = 500) String> instructions,
        Boolean active
) {
}
