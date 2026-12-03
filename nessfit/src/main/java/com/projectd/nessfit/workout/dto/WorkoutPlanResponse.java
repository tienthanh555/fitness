package com.projectd.nessfit.workout.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record WorkoutPlanResponse(
        UUID id,
        UUID userId,
        String name,
        String goal,
        String description,
        String status,
        List<WorkoutDayResponse> days,
        Instant createdAt,
        Instant updatedAt
) {
}
