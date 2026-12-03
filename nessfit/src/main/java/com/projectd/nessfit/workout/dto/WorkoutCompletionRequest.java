package com.projectd.nessfit.workout.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;

public record WorkoutCompletionRequest(@NotNull @PastOrPresent LocalDate scheduledDate) {
}
