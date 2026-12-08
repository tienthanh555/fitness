package com.projectd.nessfit.food.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ExternalFoodSearchItem(
        String provider,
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
        Instant sourceUpdatedAt,
        boolean alreadyImported,
        UUID importedFoodId,
        String duplicateReason
) {
}
