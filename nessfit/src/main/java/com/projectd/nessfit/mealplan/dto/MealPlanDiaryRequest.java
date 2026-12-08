package com.projectd.nessfit.mealplan.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record MealPlanDiaryRequest(
        @Min(0) @Max(6) int dayIndex,
        LocalDate logDate
) { }
