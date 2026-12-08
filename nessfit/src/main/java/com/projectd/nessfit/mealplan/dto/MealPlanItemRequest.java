package com.projectd.nessfit.mealplan.dto;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record MealPlanItemRequest(
        @NotNull UUID foodId,
        @NotNull @Positive BigDecimal quantityGrams,
        Integer displayOrder
) { }
