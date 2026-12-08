package com.projectd.nessfit.mealplan.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import com.projectd.nessfit.food.domain.MealType;

public record MealPlanRegenerateRequest(
        @Min(0) @Max(6) int dayIndex,
        @NotNull MealType mealType
) { }
