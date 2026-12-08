package com.projectd.nessfit.mealplan.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record MealPlanGenerateRequest(
        LocalDate startDate,
        @Size(max = 150) String name,
        @Positive Integer calories,
        @Positive BigDecimal proteinGrams,
        @Positive BigDecimal carbohydratesGrams,
        @Positive BigDecimal fatGrams,
        @Min(1) @Max(98) Integer breakfastPercent,
        @Min(1) @Max(98) Integer lunchPercent,
        @Min(1) @Max(98) Integer dinnerPercent
) { }
