package com.projectd.nessfit.workout.dto;

import java.util.List;

public record WorkoutDayResponse(
        String dayOfWeek,
        boolean restDay,
        String title,
        List<WorkoutPlanExerciseResponse> exercises
) {
}
