package com.projectd.nessfit.food.external;

import java.math.BigDecimal;
import java.time.Instant;

import com.projectd.nessfit.food.domain.FoodSourceProvider;

public record ExternalFoodItem(
        FoodSourceProvider provider,
        String externalId,
        String name,
        BigDecimal caloriesPer100g,
        BigDecimal proteinPer100g,
        BigDecimal carbohydratesPer100g,
        BigDecimal fatPer100g,
        BigDecimal fiberPer100g,
        BigDecimal sugarPer100g,
        BigDecimal sodiumMgPer100g,
        String sourceUrl,
        Instant sourceUpdatedAt
) {
}
