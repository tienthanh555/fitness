package com.projectd.nessfit.mealplan.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import com.projectd.nessfit.food.domain.MealType;

public record MealPlanMealRequest(
        @NotNull MealType mealType,
        @NotEmpty List<@Valid MealPlanItemRequest> items
) { }
