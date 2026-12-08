package com.projectd.nessfit.mealplan.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import com.projectd.nessfit.mealplan.domain.MealPlanStatus;

public record MealPlanUpdateRequest(
        @NotBlank @Size(max = 150) String name,
        @NotNull LocalDate startDate,
        @NotNull MealPlanStatus status,
        @Positive int calories,
        @Positive BigDecimal proteinGrams,
        @Positive BigDecimal carbohydratesGrams,
        @Positive BigDecimal fatGrams,
        @Min(1) @Max(98) int breakfastPercent,
        @Min(1) @Max(98) int lunchPercent,
        @Min(1) @Max(98) int dinnerPercent,
        @NotNull @Size(min = 7, max = 7) List<@Valid MealPlanDayRequest> days
) { }
