package com.projectd.nessfit.workout.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record WorkoutCompletionResponse(UUID id, UUID planId, String planName, LocalDate scheduledDate,
        Instant completedAt) {
}
