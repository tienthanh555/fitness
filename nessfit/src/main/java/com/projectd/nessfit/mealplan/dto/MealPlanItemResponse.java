package com.projectd.nessfit.mealplan.dto;

import java.math.BigDecimal;
import java.util.UUID;

import com.projectd.nessfit.mealplan.domain.MealPlanItem;

public record MealPlanItemResponse(
        UUID id, UUID foodId, String foodName, int displayOrder, BigDecimal quantityGrams,
        BigDecimal calories, BigDecimal proteinGrams, BigDecimal carbohydratesGrams, BigDecimal fatGrams
) {
    public static MealPlanItemResponse from(MealPlanItem item) {
        return new MealPlanItemResponse(item.getId(), item.getFood().getId(), item.getFoodNameSnapshot(),
                item.getDisplayOrder(), item.getQuantityGrams(), item.getCalories(), item.getProteinGrams(),
                item.getCarbohydratesGrams(), item.getFatGrams());
    }
}
