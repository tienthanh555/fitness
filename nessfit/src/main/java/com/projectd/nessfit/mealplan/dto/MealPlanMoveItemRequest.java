package com.projectd.nessfit.mealplan.dto;

import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import com.projectd.nessfit.food.domain.MealType;

public record MealPlanMoveItemRequest(
        @NotNull UUID itemId,
        @Min(0) @Max(6) int sourceDayIndex,
        @NotNull MealType sourceMealType,
        @Min(0) @Max(6) int targetDayIndex,
        @NotNull MealType targetMealType
) { }
