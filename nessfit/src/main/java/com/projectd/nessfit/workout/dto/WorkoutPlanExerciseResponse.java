package com.projectd.nessfit.workout.dto;

import java.util.UUID;

public record WorkoutPlanExerciseResponse(
        UUID id,
        UUID exerciseId,
        String exerciseName,
        String trackingType,
        int sets,
        Integer reps,
        Integer seconds,
        int displayOrder,
        boolean exerciseAvailable
) {
}
