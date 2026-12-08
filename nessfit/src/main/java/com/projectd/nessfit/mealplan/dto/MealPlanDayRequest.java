package com.projectd.nessfit.mealplan.dto;

import java.time.DayOfWeek;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record MealPlanDayRequest(
        @Min(0) @Max(6) int dayIndex,
        @NotNull DayOfWeek dayOfWeek,
        @NotEmpty List<@Valid MealPlanMealRequest> meals
) { }
