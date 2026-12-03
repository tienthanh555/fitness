package com.projectd.nessfit.workout.dto;

import java.util.List;
import java.util.UUID;

public record ExerciseResponse(
        UUID id,
        String name,
        String muscleGroup,
        String equipment,
        String difficulty,
        String trackingType,
        List<String> instructions,
        boolean active
) {
}
